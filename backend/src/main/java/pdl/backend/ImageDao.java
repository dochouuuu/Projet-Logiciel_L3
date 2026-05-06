package pdl.backend;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import java.sql.Connection;
import java.sql.Array;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.net.URLConnection;
import org.springframework.core.io.ClassPathResource;

import org.springframework.http.MediaType;
import org.springframework.stereotype.Repository;

import com.pgvector.PGvector;

import boofcv.io.image.ConvertBufferedImage;
import boofcv.struct.image.GrayU8;

import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

@Repository
public class ImageDao implements Dao<Image>, InitializingBean {

  @Autowired
  private JdbcTemplate jdbcTemplate;

  private final Map<Long, Image> images = new HashMap<>();
  String path = "src/main/resources/images";

  public ImageDao() {
    // Charge une image test.jpg depuis "src/main/resources/images"
    final ClassPathResource imgFile = new ClassPathResource("images/test.jpg");
    byte[] fileContent;

    try {
      fileContent = Files.readAllBytes(imgFile.getFile().toPath());

      BufferedImage img = ImageIO.read(new ByteArrayInputStream(fileContent));

      int width = img.getWidth();
      int height = img.getHeight();

      String type = URLConnection.guessContentTypeFromName(imgFile.getFilename());
      if (type == null) {
        type = "image/jpeg";
      }

      Image imgObj = new Image("logo.jpg", fileContent, type, width, height, List.of("exemple", "image"));

      images.put(imgObj.getId(), imgObj);

      // Vérification des informations
      System.out.println("Image Info: " + imgObj.getName());
      System.out.println("Type: " + imgObj.getType());
      System.out.println("Width: " + imgObj.getWidth());
      System.out.println("Height: " + imgObj.getHeight());
    } catch (IOException e) {
      e.printStackTrace();
    }
  }

  public Map<String, Integer> getImageStats() {
    // Requête pour les dimensions et les types d'images
    String sqlGeneral = "SELECT " +
        "MAX(width) as max_w, " +
        "MAX(height) as max_h, " +
        "COUNT(*) as total, " +
        "SUM(CASE WHEN type LIKE '%jpeg%' OR type LIKE '%jpg%' THEN 1 ELSE 0 END) as count_jpg, " +
        "SUM(CASE WHEN type LIKE '%png%' THEN 1 ELSE 0 END) as count_png " +
        "FROM images";

    // Requête spécifique pour compter les mots-clés uniques dans le tableau
    String sqlKeywords = "SELECT COUNT(DISTINCT k) FROM images, UNNEST(keywords) as k";

    Map<String, Object> result = jdbcTemplate.queryForMap(sqlGeneral);
    Integer keywordCount = jdbcTemplate.queryForObject(sqlKeywords, Integer.class);

    Map<String, Integer> stats = new HashMap<>();

    // Si la table est vide, result peut contenir des nulls
    stats.put("maxWidth", result.get("max_w") != null ? (Integer) result.get("max_w") : 0);
    stats.put("maxHeight", result.get("max_h") != null ? (Integer) result.get("max_h") : 0);
    stats.put("totalImages", result.get("total") != null ? ((Number) result.get("total")).intValue() : 0);
    stats.put("jpgCount", result.get("count_jpg") != null ? ((Number) result.get("count_jpg")).intValue() : 0);
    stats.put("pngCount", result.get("count_png") != null ? ((Number) result.get("count_png")).intValue() : 0);
    stats.put("totalKeywords", keywordCount != null ? keywordCount : 0);

    return stats;
  }

  public List<Image> searchImages(String name, String sizeCategory, String type, List<String> keywords) {
    // On récupère la largeur max pour calculer les tranches
    int maxW = getImageStats().get("maxWidth");

    return images.values().stream()
        .filter(image -> (name == null || name.isBlank() || image.getName().toLowerCase().contains(name.toLowerCase())))
        .filter(image -> {
          if (sizeCategory == null || sizeCategory.equalsIgnoreCase("all") || sizeCategory.isBlank()) {
            return true;
          }

          int w = image.getWidth();
          // Calcul des paliers dynamiques
          int smallThreshold = (int) (maxW * 0.33);
          int mediumThreshold = (int) (maxW * 0.66);

          switch (sizeCategory.toLowerCase()) {
            case "small":
              return w < smallThreshold;
            case "medium":
              return w >= smallThreshold && w <= mediumThreshold;
            case "large":
              return w > mediumThreshold;
            default:
              return true;
          }
        })
        .filter(image -> {
          if (type == null || type.isBlank() || type.equalsIgnoreCase("all")) {
            return true;
          }
          String imgType = image.getType().toLowerCase();
          String search = type.toLowerCase();
          if (search.equals("jpg"))
            search = "jpeg";
          return imgType.contains(search);
        })
        .filter(image -> (keywords == null || keywords.isEmpty() || image.getKeywords().containsAll(keywords)))
        .collect(Collectors.toList());
  }

  @Override
  public void afterPropertiesSet() throws Exception {
    File dir = new File(path);

    // Vérifier si le dossier existe
    if (!dir.exists() || !dir.isDirectory()) {
      throw new Exception("Le dossier images est introuvable : " + dir.getAbsolutePath());
    }

    // Création des tables
    jdbcTemplate.execute("""
            CREATE TABLE IF NOT EXISTS images (
                id BIGSERIAL PRIMARY KEY,
                name VARCHAR(255),
                type VARCHAR(255),
                width INT,
                height INT,
                keywords TEXT[]
            )
        """);

    jdbcTemplate.execute("""
            CREATE TABLE IF NOT EXISTS descriptors (
                image_id BIGINT PRIMARY KEY REFERENCES images(id) ON DELETE CASCADE,
                gradient vector(16),
                huesat vector(256),
                rgb vector(512)
            )
        """);

    // Scanner le dossier images et ajouter les fichiers absents de la BDD
    File[] files = dir.listFiles();
    if (files != null) {
      for (File item : files) {
        if (!item.isFile()) {
          continue; // Ignore les sous-dossiers
        }

        String name = item.getName().toLowerCase();

        MediaType mediaType;
        if (name.endsWith(".png")) {
          mediaType = MediaType.IMAGE_PNG;
        } else if (name.endsWith(".jpg") || name.endsWith(".jpeg")) {
          mediaType = MediaType.IMAGE_JPEG;
        } else {
          continue; // Ignore les fichiers non supportés
        }

        // Vérifie si l'image existe déjà dans la base
        Integer count = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM images WHERE name = ?",
            Integer.class,
            item.getName());

        if (count != null && count > 0) {
          continue; // Il existe déjà en base de données
        }

        try {
          // Lecture du fichier image
          byte[] data = Files.readAllBytes(item.toPath());
          BufferedImage bufferedImage = ImageIO.read(new ByteArrayInputStream(data));

          if (bufferedImage == null) {
            continue; // Fichier corrompu ou non lisible
          }

          int width = bufferedImage.getWidth();
          int height = bufferedImage.getHeight();

          // Construire l'objet Image (sans mots-clés)
          Image img = new Image(item.getName(), data, mediaType.toString(), width, height, new ArrayList<>());

          // Calcul des descripteurs
          GrayU8 gray = ConvertBufferedImage.convertFrom(bufferedImage, (GrayU8) null);
          img.setGradientDescriptor(ImageDescriptor.gradientHistogram(gray, 16));
          img.setHueSatDescriptor(ImageDescriptor.hueSaturationHistogram(bufferedImage, 16, 16));
          img.setRgbDescriptor(ImageDescriptor.rgbHistogram(bufferedImage, 8));

          create(img);

        } catch (IOException e) {
          throw new RuntimeException("Erreur lors du chargement du fichier image : " + item.getName(), e);
        }
      }
    }

    // Recharger la HashMap mémoire depuis la base
    images.clear();

    // CHarger les métadonnées de la table images
    jdbcTemplate.query("SELECT id, name, type, width, height, keywords FROM images", res -> {
      long id = res.getLong("id");
      String name = res.getString("name");
      String type = res.getString("type");
      int width = res.getInt("width");
      int height = res.getInt("height");

      // Reconstruction de la liste de mots-clés
      List<String> keywords = new ArrayList<>();
      Array sqlArray = res.getArray("keywords");
      if (sqlArray != null) {
        String[] arr = (String[]) sqlArray.getArray();
        for (String kw : arr) {
          if (kw != null && !kw.isBlank()) {
            keywords.add(kw);
          }
        }
      }

      // Vérifie que le fichier existe encore sur le disque
      Path imagePath = Paths.get(path, name);
      if (!Files.exists(imagePath)) {
        return;
      }

      try {
        byte[] data = Files.readAllBytes(imagePath);

        // Reconstruit l'objet Image en mémoire
        Image img = new Image(name, data, type, width, height, keywords);
        img.setId(id);
        images.put(id, img);
      } catch (IOException e) {
        e.printStackTrace();
      }
    });

    // Recalculer les descripteurs manquants
    for (Image img : images.values()) {

      BufferedImage bufferedImage = ImageIO.read(new ByteArrayInputStream(img.getData()));
      GrayU8 gray = ConvertBufferedImage.convertFrom(bufferedImage, (GrayU8) null);

      // Gradient 1D manquant
      if (img.getGradientDescriptor() == null) {
        img.setGradientDescriptor(ImageDescriptor.gradientHistogram(gray, 16));
      }

      // Hue/Saturation 2D manquant
      if (img.getHueSatDescriptor() == null) {
        img.setHueSatDescriptor(ImageDescriptor.hueSaturationHistogram(bufferedImage, 16, 16));
      }

      // RGB 3D manquant
      if (img.getRgbDescriptor() == null) {
        img.setRgbDescriptor(ImageDescriptor.rgbHistogram(bufferedImage, 8));
      }

      // Sauvegarder dans la base si nécessaire
      int[] grad = img.getGradientDescriptor();
      float[] gradF = ImageDescriptor.normalize1D(grad);
      PGvector gradVector = new PGvector(gradF);

      int[] hueFlat = ImageDescriptor.flatten2D(img.getHueSatDescriptor());
      float[] hueF = ImageDescriptor.normalizeFlat(hueFlat);
      PGvector hueVector = new PGvector(hueF);

      int[] rgbFlat = ImageDescriptor.flatten3D(img.getRgbDescriptor());
      float[] rgbF = ImageDescriptor.normalizeFlat(rgbFlat);
      PGvector rgbVector = new PGvector(rgbF);

      jdbcTemplate.update("""
          INSERT INTO descriptors(image_id, gradient, huesat, rgb)
          VALUES (?, ?, ?, ?)
          ON CONFLICT (image_id) DO UPDATE SET
              gradient = EXCLUDED.gradient,
              huesat = EXCLUDED.huesat,
              rgb = EXCLUDED.rgb
          """,
          img.getId(),
          gradVector,
          hueVector,
          rgbVector);
    }
  }

  @Override
  public Optional<Image> retrieve(final long id) {
    // Chercher l'image par ID dans la table de hachage et retourner un Optional
    return Optional.ofNullable(images.get(id));
  }

  @Override
  public List<Image> retrieveAll() {
    // Retourner une liste contenant toutes les images
    return new ArrayList<>(images.values());
  }

  @Override
  public void create(final Image img) {
    try {
      // Sauvegarder le fichier sur disque
      File file = new File(path + "/" + img.getName());
      try (FileOutputStream fos = new FileOutputStream(file)) {
        fos.write(img.getData());
      }

      // Lire l'image pour récupérer largeur et hauteur
      BufferedImage bufferedImage = ImageIO.read(file);
      if (bufferedImage == null) {
        throw new RuntimeException("Le fichier n'est pas une image valide : " + img.getName());
      }

      int width = bufferedImage.getWidth();
      int height = bufferedImage.getHeight();

      // Déterminer le type MIME si non fourni
      if (img.getType() == null) {
        String type;
        if (img.getName().toLowerCase().endsWith(".jpg") || img.getName().toLowerCase().endsWith(".jpeg")) {
          type = "image/jpeg";
        } else if (img.getName().toLowerCase().endsWith(".png")) {
          type = "image/png";
        } else {
          type = "application/octet-stream";
        }
        img.setType(type);
      }

      List<String> keywords = img.getKeywords() != null
          ? new ArrayList<>(img.getKeywords())
          : new ArrayList<>();

      try (Connection conn = jdbcTemplate.getDataSource().getConnection()) {
        // Array PostgreSQL pour keywords
        Array sqlKeywordsArray = conn.createArrayOf("text", keywords.toArray());

        // Insertion dans images et récupération de l'id
        Long generatedId = jdbcTemplate.queryForObject(
            "INSERT INTO images (name, type, width, height, keywords) VALUES (?, ?, ?, ?, ?) RETURNING id",
            Long.class,
            img.getName(),
            img.getType(),
            width,
            height,
            sqlKeywordsArray);

        if (generatedId == null) {
          throw new RuntimeException("Impossible de récupérer l'id généré pour l'image " + img.getName());
        }

        img.setId(generatedId);

        // Préparation les descripteurs

        // Gradient
        int[] grad = img.getGradientDescriptor();
        float[] gradF = ImageDescriptor.normalize1D(grad);
        PGvector gradVector = new PGvector(gradF);

        // Hue/Saturation 2D
        int[] hueFlat = ImageDescriptor.flatten2D(img.getHueSatDescriptor());
        float[] hueF = ImageDescriptor.normalizeFlat(hueFlat);
        PGvector hueVector = new PGvector(hueF);

        // RGB 3D
        int[] rgbFlat = ImageDescriptor.flatten3D(img.getRgbDescriptor());
        float[] rgbF = ImageDescriptor.normalizeFlat(rgbFlat);
        PGvector rgbVector = new PGvector(rgbF);

        // Insertion dans la table descriptors
        jdbcTemplate.update(
            "INSERT INTO descriptors (image_id, gradient, huesat, rgb) VALUES (?, ?, ?, ?)",
            img.getId(),
            gradVector,
            hueVector,
            rgbVector);
      }

      // Mise à jour de l'objet en mémoire
      img.setWidth(width);
      img.setHeight(height);
      images.put(img.getId(), img);

    } catch (IOException | SQLException e) {
      e.printStackTrace();
      throw new RuntimeException("Erreur lors de l'enregistrement de l'image", e);
    }
  }

  @Override
  public void update(final Image img, final String[] params) {
    if (params == null || params.length == 0 || params[0] == null || params[0].isBlank()) {
      throw new IllegalArgumentException("Nom invalide");
    }

    String newName = params[0].trim();
    String oldName = img.getName();

    // Récupérer l'extension d'origine
    int oldDotIndex = oldName.lastIndexOf(".");
    if (oldDotIndex == -1) {
      throw new IllegalArgumentException("Nom de fichier d'origine invalide");
    }

    String originalExtension = oldName.substring(oldDotIndex); // ex: ".jpg"

    // Vérifier si le nouveau nom contient une extension
    int newDotIndex = newName.lastIndexOf(".");
    if (newDotIndex == -1) {
      // Pas d'extension fournie donc on garde celle d'origine
      newName = newName + originalExtension;
    } else {
      // Extension fournie donc elle doit être identique à l'originale
      String newExtension = newName.substring(newDotIndex);
      if (!newExtension.equalsIgnoreCase(originalExtension)) {
        throw new IllegalArgumentException("Extension invalide : elle doit rester " + originalExtension);
      }
    }

    try {
      File oldFile = new File(path + "/" + oldName);
      File newFile = new File(path + "/" + newName);

      if (!oldFile.exists()) {
        throw new RuntimeException("Fichier image introuvable");
      }

      if (newFile.exists()) {
        throw new RuntimeException("Un fichier avec ce nom existe déjà");
      }

      boolean renamed = oldFile.renameTo(newFile);
      if (!renamed) {
        throw new RuntimeException("Échec du renommage du fichier");
      }

      jdbcTemplate.update(
          "UPDATE images SET name = ? WHERE id = ?",
          newName,
          img.getId());

      img.setName(newName);
      images.put(img.getId(), img);

    } catch (Exception e) {
      throw new RuntimeException("Erreur lors du renommage de l'image", e);
    }
  }

  public void updateKeywords(Image img) {
    try {
      // S'assurer que la liste de mots-clés n'est pas nulle
      List<String> keywords = img.getKeywords() != null ? img.getKeywords() : new ArrayList<>();

      Connection conn = jdbcTemplate.getDataSource().getConnection();

      // Créer un Array PostgreSQL
      Array sqlKeywordsArray = conn.createArrayOf("text", keywords.toArray());

      // Mettre à jour la table
      jdbcTemplate.update(
          "UPDATE images SET keywords = ? WHERE id = ?",
          sqlKeywordsArray,
          img.getId());

      // Mettre à jour la HashMap en mémoire
      images.put(img.getId(), img);

      conn.close();
    } catch (SQLException e) {
      e.printStackTrace();
      throw new RuntimeException("Erreur lors de la mise à jour des mots-clés", e);
    }
  }

  @Override
  public void delete(final Image img) {
    // Supprime le fichier sur disque en premier
    Path filePath = Paths.get(path, img.getName());
    try {
      Files.deleteIfExists(filePath);
    } catch (IOException e) {
      System.err.println("Impossible de supprimer le fichier physique : " + filePath);
    }

    // Supprime de la base de données
    jdbcTemplate.update("DELETE FROM images WHERE id = ?", img.getId());

    // Supprime de la map en mémoire
    images.remove(img.getId());
  }

  public List<Map<String, Object>> findMostSimilarImages(long id, String descriptor, int limit) {
    // On utilise un INNER JOIN pour filtrer les images qui n'existent plus
    String sql = "SELECT d.image_id, d." + descriptor + " <=> " +
        "(SELECT " + descriptor + " FROM descriptors WHERE image_id = ?) AS score " +
        "FROM descriptors d " +
        "INNER JOIN images i ON d.image_id = i.id " + // Vérifie l'existence réelle
        "WHERE d.image_id != ? " +
        "ORDER BY score LIMIT ?";

    return jdbcTemplate.queryForList(sql, id, id, limit);
  }

  public void deleteAll() {
    try {
      // Supprimer toutes les entrées de la base
      jdbcTemplate.update("DELETE FROM images");

      // Vider la map mémoire
      images.clear();

      // Supprimer tous les fichiers image du dossier
      File dir = new File(path);
      File[] files = dir.listFiles();

      if (files != null) {
        for (File file : files) {
          if (file.isFile()) {
            String name = file.getName().toLowerCase();
            if (name.endsWith(".jpg") || name.endsWith(".jpeg") || name.endsWith(".png")) {
              file.delete();
            }
          }
        }
      }

    } catch (Exception e) {
      throw new RuntimeException("Erreur lors de la suppression globale des images", e);
    }
  }
}
