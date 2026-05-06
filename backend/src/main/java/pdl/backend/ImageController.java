package pdl.backend;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;

import javax.imageio.ImageIO;

import java.util.Optional;
import java.util.stream.Collectors;

import boofcv.struct.image.GrayU8;
import jakarta.annotation.PostConstruct;
import boofcv.io.image.ConvertBufferedImage;

@RestController
@RequestMapping("/images") // Toutes les routes commencent par /images
public class ImageController {

  @Autowired
  private ObjectMapper mapper;

  private final ImageDao imageDao;

  // Liste d'images préchargée en mémoire pour le jeu de rapidité
  private List<Image> cachedImages = null;

  // Score et fin de partie pour le jeu de rapidité
  private int gameScore = 0;
  private long gameEndTime = 0;

  @Autowired
  public ImageController(ImageDao imageDao) {
    this.imageDao = imageDao;
  }

  /**
   * GET /images/stats
   * Récupère les statistiques globales de la base d'images.
   */
  @GetMapping("/stats")
  public Map<String, Integer> getStats() {
    return imageDao.getImageStats();
  }

  /**
   * GET /images/search
   * Recherche d'images en fonction des critères donnés
   */
  @GetMapping(value = "/search", produces = MediaType.APPLICATION_JSON_VALUE)
  public ResponseEntity<List<Long>> searchImagesByAttributes(
      @RequestParam(required = false) String name,
      @RequestParam(required = false) String size, // CHANGEMENT : On reçoit une String "small", "medium" ou "large"
      @RequestParam(required = false) String type,
      @RequestParam(required = false) String keywords) {

    // Convertir keywords en List<String> (Ta logique actuelle est très bien)
    List<String> keywordList = (keywords != null && !keywords.isBlank())
        ? Arrays.stream(keywords.split(","))
            .map(String::trim)
            .filter(s -> !s.isEmpty())
            .toList()
        : null;

    // Recherche via le DAO avec les nouveaux paramètres
    // On passe 'size' à la place de width et height
    List<Image> images = imageDao.searchImages(
        name,
        size,
        type,
        keywordList);

    if (images.isEmpty()) {
      return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
    }

    // Renvoie uniquement les IDs
    List<Long> ids = images.stream().map(Image::getId).toList();
    return ResponseEntity.ok(ids);
  }

  /**
   * GET /images/{id}
   * Retourne l'image correspondant à l'id donné
   */
  @GetMapping("/{id}")
  public ResponseEntity<byte[]> getImage(@PathVariable("id") long id) {

    Optional<Image> imageOpt = imageDao.retrieve(id);

    if (imageOpt.isPresent()) {
      Image image = imageOpt.get();

      return ResponseEntity
          .ok()
          .contentType(MediaType.parseMediaType(image.getType()))
          .body(image.getData());
    }

    return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
  }

  /**
   * DELETE /images/{id}
   */
  @DeleteMapping("/{id}")
  public ResponseEntity<Void> deleteImage(@PathVariable("id") long id) {

    Optional<Image> imageOpt = imageDao.retrieve(id);

    if (imageOpt.isPresent()) {
      imageDao.delete(imageOpt.get());
      return ResponseEntity.noContent().build();
    }

    return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
  }

  /**
   * POST /images
   * Ajout d'une image JPEG
   * Calcule automatiquement les 3 descripteurs (gradient, hue/sat, rgb)
   */

  @PostMapping
  public ResponseEntity<?> addImage(@RequestParam("file") MultipartFile file, RedirectAttributes redirectAttributes) {

    String contentType = file.getContentType();

    /// Vérifie le type MIME supporté
    if (!MediaType.IMAGE_JPEG_VALUE.equals(contentType) &&
        !MediaType.IMAGE_PNG_VALUE.equals(contentType)) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST)
          .body("Le fichier doit être une image JPEG ou PNG");
    }

    try {
      byte[] bytes = file.getBytes();

      // Lire l'image pour récupérer largeur et hauteur
      BufferedImage bufferedImage = ImageIO.read(new ByteArrayInputStream(bytes));

      if (bufferedImage == null) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
            .body("Le fichier n'est pas une image valide");
      }

      GrayU8 gray = ConvertBufferedImage.convertFrom(bufferedImage, (GrayU8) null);

      // 1D gradient
      int[] descriptor = ImageDescriptor.gradientHistogram(gray, 16);

      // 2D Hue/Saturation
      int[][] hueSatDescriptor = ImageDescriptor.hueSaturationHistogram(bufferedImage, 16, 16);

      // 3D RGB
      int[][][] rgbDescriptor = ImageDescriptor.rgbHistogram(bufferedImage, 8);

      int width = bufferedImage.getWidth();
      int height = bufferedImage.getHeight();

      // Initialiser la liste de mots-clés à vide
      List<String> keywords = new ArrayList<>();

      Image newImage = new Image(file.getOriginalFilename(), bytes, contentType,
          width, height, keywords);

      // Stockage des descripteurs
      newImage.setGradientDescriptor(descriptor);
      newImage.setHueSatDescriptor(hueSatDescriptor);
      newImage.setRgbDescriptor(rgbDescriptor);

      // Ajouter dans la base et en mémoire
      imageDao.create(newImage);

      return ResponseEntity.status(HttpStatus.CREATED).build();

    } catch (IOException e) {
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
          .body("Erreur lors de l'upload du fichier");
    }
  }

  /**
   * PUT /images/{id}/keywords
   * Ajoute un mot-clé à une image
   */
  @PutMapping("/{id}/keywords")
  public ResponseEntity<Void> addKeywordToImage(@PathVariable("id") long id, @RequestParam("tag") String tag) {

    Optional<Image> imageOpt = imageDao.retrieve(id);

    if (imageOpt.isEmpty()) {
      return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
    }

    Image image = imageOpt.get();

    // Vérifier que la liste de mots-clés est modifiable
    if (image.getKeywords() == null) {
      image.setKeywords(new ArrayList<>());
    } else if (!(image.getKeywords() instanceof ArrayList)) {
      image.setKeywords(new ArrayList<>(image.getKeywords()));
    }

    // Ajouter le nouveau mot-clé si absent
    if (!image.getKeywords().contains(tag)) {
      image.getKeywords().add(tag);
      imageDao.updateKeywords(image);
    }

    return ResponseEntity.noContent().build(); // 204 No Content
  }

  /**
   * DELETE /images/{id}/keywords
   * Supprimer un mot-clé à l'image id
   */
  @DeleteMapping("/{id}/keywords")
  public ResponseEntity<Void> deleteKeywordFromImage(
      @PathVariable("id") long id,
      @RequestParam("tag") String tag) {

    // Vérifier que l'image existe
    Optional<Image> imageOpt = imageDao.retrieve(id);
    if (imageOpt.isEmpty()) {
      return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
    }

    Image image = imageOpt.get();

    // Vérifier que la liste de mots-clés est modifiable
    if (image.getKeywords() == null || !(image.getKeywords() instanceof ArrayList)) {
      image.setKeywords(new ArrayList<>(image.getKeywords() != null ? image.getKeywords() : new ArrayList<>()));
    }

    // Vérifier que le mot-clé existe dans la liste
    if (!image.getKeywords().contains(tag)) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
    }

    // Supprimer le mot-clé
    image.getKeywords().remove(tag);

    imageDao.updateKeywords(image);

    return ResponseEntity.noContent().build(); // 204 No Content
  }

  /**
   * GET /images
   * Retourne la liste des images (id + name)
   * Utilisé pour afficher la galerie
   */
  @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
  @ResponseBody
  public ResponseEntity<ArrayNode> getImageList() {

    ArrayNode nodes = mapper.createArrayNode();

    imageDao.retrieveAll().forEach(image -> nodes.addObject()
        .put("id", image.getId())
        .put("name", image.getName()));

    return ResponseEntity.status(HttpStatus.OK).body(nodes);
  }

  /**
   * GET /images/id/metadata
   * Retourne la liste des méta-données de l’image d’identifiant id :
   * - nom
   * - type
   * - taille
   * - histogrammes (gradient, hue/sat, rgb)
   * - mots-clés
   */
  @GetMapping(value = "/{id}/metadata", produces = MediaType.APPLICATION_JSON_VALUE)
  @ResponseBody
  public ResponseEntity<ObjectNode> getImageMetadata(@PathVariable Long id) {

    Optional<Image> image0 = imageDao.retrieve(id);

    if (image0.isEmpty()) {
      return ResponseEntity.notFound().build();
    }

    Image image = image0.get();

    ObjectNode node = mapper.createObjectNode();

    node.put("Name", image.getName());
    node.put("Type", image.getType()); // renvoie null car type jamais utilise
    node.put("Size", image.getHeight() + "*" + image.getWidth());

    // Gradient 1D
    ArrayNode gradNode = mapper.createArrayNode();
    int[] descriptor = image.getGradientDescriptor();
    if (descriptor != null) {
      for (int val : descriptor) {
        gradNode.add(val);
      }
    }
    node.set("Gradient", gradNode);

    // Mots-clés
    ArrayNode keywordsNode = mapper.createArrayNode();
    for (String kw : image.getKeywords()) {
      keywordsNode.add(kw);
    }
    node.set("Keywords", keywordsNode);

    // Hue/Saturation 2D
    ArrayNode hueSatNode = mapper.createArrayNode();

    if (image.getHueSatDescriptor() != null) {
      for (int i = 0; i < image.getHueSatDescriptor().length; i++) {
        ArrayNode row = mapper.createArrayNode();
        for (int j = 0; j < image.getHueSatDescriptor()[i].length; j++) {
          row.add(image.getHueSatDescriptor()[i][j]);
        }
        hueSatNode.add(row);
      }
    }

    node.set("HueSaturation", hueSatNode);

    // RGB 3D
    ArrayNode rgbNode = mapper.createArrayNode();

    if (image.getRgbDescriptor() != null) {
      for (int i = 0; i < image.getRgbDescriptor().length; i++) {
        ArrayNode plane = mapper.createArrayNode();

        for (int j = 0; j < image.getRgbDescriptor()[i].length; j++) {
          ArrayNode row = mapper.createArrayNode();

          for (int k = 0; k < image.getRgbDescriptor()[i][j].length; k++) {
            row.add(image.getRgbDescriptor()[i][j][k]);
          }

          plane.add(row);
        }

        rgbNode.add(plane);
      }
    }

    node.set("RGBHistogram", rgbNode);

    return ResponseEntity.ok(node); // 200 OK
  }

  /**
   * GET /images/keywords
   * Retourne la liste de tous les mots-clés attribués aux images
   */
  @GetMapping(value = "/keywords", produces = MediaType.APPLICATION_JSON_VALUE)
  @ResponseBody
  public ResponseEntity<ArrayNode> getImagesKeywords() {

    ArrayNode nodes = mapper.createArrayNode();

    imageDao.retrieveAll().stream()
        .flatMap(image -> image.getKeywords().stream())
        .filter(kw -> kw != null && !kw.isBlank()) // Éviter null / vide
        .distinct()
        .sorted() // tri alphabétique
        .forEach(nodes::add);

    return ResponseEntity.ok(nodes);
  }

  /**
   * GET /images/{id}/similar
   * Retourne les images les plus similaires à l'image spécifiée par l'id, selon
   * un descripteur donné (gradient ou huesat ou rgb)
   */
  @GetMapping(value = "/{id}/similar", produces = MediaType.APPLICATION_JSON_VALUE)
  @ResponseBody
  public ResponseEntity<ArrayNode> getSimilarImages(
      @PathVariable("id") long id,
      @RequestParam("number") int number,
      @RequestParam("descriptor") String descriptor) {

    Optional<Image> imageOpt = imageDao.retrieve(id);
    if (imageOpt.isEmpty()) {
      return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
    }

    // Vérification du descripteur
    if (!descriptor.equals("gradient") &&
        !descriptor.equals("huesat") &&
        !descriptor.equals("rgb")) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
    }

    // récupère directement id, score depuis SQL
    List<Map<String, Object>> results = imageDao.findMostSimilarImages(id, descriptor, number);

    ArrayNode array = mapper.createArrayNode();

    for (Map<String, Object> row : results) {
      ObjectNode node = mapper.createObjectNode();

      long similarId = ((Number) row.get("image_id")).longValue();
      double score = ((Number) row.get("score")).doubleValue();

      node.put("id", similarId);
      node.put("score", score);

      array.add(node);
    }

    return ResponseEntity.ok(array);
  }

  /**
   * GET /images/{id}/download
   * Télécharge l'image sur le disque
   */
  @GetMapping("/{id}/download")
  public ResponseEntity<byte[]> downloadImage(@PathVariable("id") long id) {
    Optional<Image> imageOpt = imageDao.retrieve(id);

    if (imageOpt.isEmpty()) {
      return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
    }

    Image image = imageOpt.get();

    return ResponseEntity.ok()
        .header("Content-Disposition", "attachment; filename=\"" + image.getName() + "\"")
        .contentType(MediaType.parseMediaType(image.getType()))
        .body(image.getData());
  }

  /**
   * DELETE /images/
   * Suppression plusieurs images
   */
  @DeleteMapping
  public ResponseEntity<Void> deleteAllImages() {
    try {
      imageDao.deleteAll();
      return ResponseEntity.noContent().build(); // 204
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build(); // 500
    }
  }

  /**
   * PUT /images/{id}/rename
   * Renommer le nom d'un image id
   */
  @PutMapping("/{id}/rename")
  public ResponseEntity<?> renameImage(
      @PathVariable("id") long id,
      @RequestParam("name") String newName) {

    if (newName == null || newName.isBlank()) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Nom invalide");
    }

    Optional<Image> imageOpt = imageDao.retrieve(id);
    if (imageOpt.isEmpty()) {
      return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
    }

    try {
      imageDao.update(imageOpt.get(), new String[] { newName });
      return ResponseEntity.ok().build();
    } catch (IllegalArgumentException e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
    }
  }

  /**
    * Import de plusieurs images en même temps
   */ 
  @PostMapping("/multiple")
  public ResponseEntity<?> addMultipleImages(@RequestParam("files") MultipartFile[] files) {

    if (files == null || files.length == 0) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST)
          .body("Aucun fichier fourni");
    }

    List<Image> imagesToCreate = new ArrayList<>();

    try {
      // Validation complète de tous les fichiers
      for (MultipartFile file : files) {
        String contentType = file.getContentType();

        if (!MediaType.IMAGE_JPEG_VALUE.equals(contentType) &&
            !MediaType.IMAGE_PNG_VALUE.equals(contentType)) {
          return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE)
              .body("Une ou plusieurs images possèdent un format non supporté");
        }

        byte[] bytes = file.getBytes();
        BufferedImage bufferedImage = ImageIO.read(new ByteArrayInputStream(bytes));

        if (bufferedImage == null) {
          return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE)
              .body("Une ou plusieurs images sont corrompues ou illisibles");
        }

        GrayU8 gray = ConvertBufferedImage.convertFrom(bufferedImage, (GrayU8) null);

        int[] descriptor = ImageDescriptor.gradientHistogram(gray, 16);
        int[][] hueSatDescriptor = ImageDescriptor.hueSaturationHistogram(bufferedImage, 16, 16);
        int[][][] rgbDescriptor = ImageDescriptor.rgbHistogram(bufferedImage, 8);

        int width = bufferedImage.getWidth();
        int height = bufferedImage.getHeight();

        Image newImage = new Image(
            file.getOriginalFilename(),
            bytes,
            contentType,
            width,
            height,
            new ArrayList<>());

        newImage.setGradientDescriptor(descriptor);
        newImage.setHueSatDescriptor(hueSatDescriptor);
        newImage.setRgbDescriptor(rgbDescriptor);

        imagesToCreate.add(newImage);
      }

      // Si tout est valide, alors on insère tout
      for (Image img : imagesToCreate) {
        imageDao.create(img);
      }

      return ResponseEntity.status(HttpStatus.CREATED).build();

    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
          .body("Erreur lors du traitement des fichiers");
    }
  }


  /**
   *Jeu de l'image la plus similaire  
  */ 
  @CrossOrigin(origins = "http://localhost:5173")
  @RequestMapping(value = "/game/similarity", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
  @ResponseBody
  public ResponseEntity<ObjectNode> getGame(
      @RequestParam("descriptor") String descriptor) {

    // 1) Choisir une image cible aléatoire
    List<Image> allImages = imageDao.retrieveAll();
    long id = allImages.get(new Random().nextInt(allImages.size())).getId();

    // 2) Vérifier que l'image existe
    Optional<Image> imageOpt = imageDao.retrieve(id);
    if (imageOpt.isEmpty()) {
      return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
    }

    // 3) Vérifier le descripteur
    if (!descriptor.equals("gradient") &&
        !descriptor.equals("huesat") &&
        !descriptor.equals("rgb")) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
    }

    // 4) Récupérer les images similaires
    List<Map<String, Object>> similar = imageDao.findMostSimilarImages(id, descriptor, 5);
    if (similar.isEmpty()) {
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
    }

    // 5) Choisir la bonne réponse
    long correctId = ((Number) similar.get(0).get("image_id")).longValue();
    if (correctId == id && similar.size() > 1) {
      correctId = ((Number) similar.get(1).get("image_id")).longValue();
    }

    final long finalCorrectId = correctId;

    // 6) Choisir 2 mauvaises réponses aléatoires
    List<Long> wrong = allImages.stream()
        .map(Image::getId)
        .filter(i -> i != id && i != finalCorrectId)
        .collect(Collectors.toList());

    Collections.shuffle(wrong); // Mélanger pour éviter toujours les mêmes
    wrong = wrong.stream().limit(2).toList(); // EXACTEMENT 2 mauvaises

    // 7) Construire les 3 choix
    List<Long> choices = new ArrayList<>();
    choices.add(correctId);
    choices.addAll(wrong);

    Collections.shuffle(choices);

    // 8) Construire le JSON
    ObjectNode result = mapper.createObjectNode();
    ArrayNode choicesArray = mapper.createArrayNode();

    for (Long c : choices) {
      choicesArray.add(c);
    }

    result.put("target", id);
    result.set("choices", choicesArray);
    result.put("correct", correctId);

    return ResponseEntity.ok(result);
  }


  // Jeu de rapidité de clic

  /**
   * Charge les images en mémoire uniquement au premier appel.
   * Pas de @PostConstruct → les tests ne sont pas impactés.
   */
  private void ensureImagesLoaded() {
      if (cachedImages == null) {
          cachedImages = imageDao.retrieveAll();
      }
  }

  /**
   * Démarrer une partie
  */
  @PostMapping(value = "/clickgame/start", produces = MediaType.TEXT_PLAIN_VALUE)
  public ResponseEntity<String> startGame() {

     // Charger les images
      ensureImagesLoaded();

      // Réinitialiser score + timer
      gameScore = 0;
      gameEndTime = System.currentTimeMillis() + 15_000;

      // Choisir une image aléatoire
      long id = pickRandomImageId();

      return ResponseEntity.ok(String.valueOf(id));
  }

  /**
   * Gestion du clic
  */
  @PostMapping(value = "/clickgame/click", produces = MediaType.TEXT_PLAIN_VALUE)
  public ResponseEntity<String> click() {

      // Vérifier si la partie est terminée
      if (System.currentTimeMillis() > gameEndTime) {
          return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                  .body("La partie est terminée !");
      }
      gameScore++;

      // Retourner une nouvelle image aléatoire
      long id = pickRandomImageId();

      return ResponseEntity.ok(String.valueOf(id));
  }

  /**
   * Récupère le score et le temps restant
  */
  @GetMapping("/clickgame/score")
  public ResponseEntity<String> getScore() {

    // Si aucune partie n'a été lancée, on renvoie une erreur
    if (gameEndTime == 0) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body("Aucune partie active !");
    }

    // Calcul du temps restant
    long remainingMs = gameEndTime - System.currentTimeMillis();
    int remainingSec = (int) Math.max(remainingMs / 1000, 0);

    // Réponse envoyée au frontend sous forme de texte
    return ResponseEntity.ok(
            "Score : " + gameScore + ", Temps restant : " + remainingSec + "s"
    );
  }

  /**
   * Choisit une image aléatoire
   */
  private long pickRandomImageId() {

      // Charger les images par sécurité
      ensureImagesLoaded();

      return cachedImages.get(new Random().nextInt(cachedImages.size())).getId();
  }

}