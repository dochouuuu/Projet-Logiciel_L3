package pdl.backend;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.doThrow;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;

import java.util.List;
import java.util.ArrayList;
import java.util.Optional;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.DataSourceTransactionManagerAutoConfiguration;
import org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.test.web.servlet.result.MockMvcResultMatchers;

@SpringBootTest
@AutoConfigureMockMvc
@EnableAutoConfiguration(exclude = {
		DataSourceAutoConfiguration.class,
		DataSourceTransactionManagerAutoConfiguration.class,
		HibernateJpaAutoConfiguration.class
})
public class ImageControllerTests {

	@MockitoBean
	private ImageDao imageDao;

	@MockitoBean
	private Image image;

	@Autowired
	private MockMvc mockMvc;

	@Test
	public void getImageShouldReturnSuccess() throws Exception {

		when(imageDao.retrieve(0)).thenReturn(Optional.of(image));
		when(image.getType()).thenReturn("image/jpeg");
		when(image.getData()).thenReturn(new byte[] { 1, 2, 3 });

		this.mockMvc.perform(get("/images/0"))
				.andExpect(status().isOk());

		verify(imageDao).retrieve(0);
	}

	@Test
	public void getImageShouldReturnNotFound() throws Exception {
		when(imageDao.retrieve(0)).thenReturn(Optional.empty());

		this.mockMvc.perform(get("/images/0"))
				.andExpect(status().isNotFound());

		// Vérifie que le contrôleur a bien demandé au DAO
		verify(imageDao).retrieve(0);
	}

	@Test
	public void addImageShouldReturnSuccess() throws Exception {
		// Charge un vrai fichier test.jpg depuis src/main/resources
		ClassPathResource resource = new ClassPathResource("/images/test.jpg");
		byte[] bytes = Files.readAllBytes(resource.getFile().toPath());

		// Fabrique une requête multipart avec un fichier JPEG
		MockMultipartFile file = new MockMultipartFile(
				"file", // nom du param @RequestParam("file")
				"test.jpg", // nom original
				MediaType.IMAGE_JPEG_VALUE,
				bytes);

		this.mockMvc.perform(
				MockMvcRequestBuilders.multipart("/images").file(file)).andExpect(status().isCreated());

		verify(imageDao).create(any(Image.class));
	}

	@Test
	public void addImageShouldReturnUnsupportedMediaType() throws Exception {
		MockMultipartFile file = new MockMultipartFile(
				"file",
				"test.png",
				MediaType.IMAGE_PNG_VALUE,
				"dummy".getBytes());

		this.mockMvc.perform(
				MockMvcRequestBuilders.multipart("/images").file(file))
				.andExpect(status().isBadRequest());

		verify(imageDao, never()).create(any(Image.class));
	}

	@Test
	public void deleteAllImagesShouldReturnNoContent() throws Exception {
		this.mockMvc.perform(delete("/images"))
				.andExpect(status().isNoContent());

		verify(imageDao).deleteAll();
	}

	@Test
	public void deleteImageShouldReturnNotFound() throws Exception {
		when(imageDao.retrieve(0)).thenReturn(Optional.empty());

		this.mockMvc.perform(delete("/images/0"))
				.andExpect(status().isNotFound());

		verify(imageDao).retrieve(0);
		verify(imageDao, never()).delete(any(Image.class));
	}

	@Test
	public void deleteImageShouldReturnSuccess() throws Exception {
		when(imageDao.retrieve(0)).thenReturn(Optional.of(image));

		this.mockMvc.perform(delete("/images/0"))
				.andExpect(status().isNoContent());

		verify(imageDao).retrieve(0);
		verify(imageDao).delete(image);
	}

	@Test
	public void deleteAllImagesShouldReturnInternalServerError() throws Exception {
		doThrow(new RuntimeException()).when(imageDao).deleteAll();

		this.mockMvc.perform(delete("/images"))
				.andExpect(status().isInternalServerError());

		verify(imageDao).deleteAll();
	}

	@Test
	public void getImageListShouldReturnSuccess() throws Exception {
		when(imageDao.retrieveAll()).thenReturn(new ArrayList<>());

		this.mockMvc.perform(get("/images"))
				.andExpect(status().isOk())
				.andExpect(content().contentType(MediaType.APPLICATION_JSON));

		verify(imageDao).retrieveAll();
	}

	@Test
	public void searchImagesByNameShouldReturnResults() throws Exception {
		Image img = new Image("test.jpg", new byte[] {}, "image/jpeg", 100, 100, List.of());
		img.setId(1L);
		List<Image> result = List.of(img);

		// Suppression du 5ème argument
		when(imageDao.searchImages("test", null, null, null)).thenReturn(result);

		mockMvc.perform(MockMvcRequestBuilders.get("/images/search")
				.param("name", "test"))
				.andExpect(MockMvcResultMatchers.status().isOk())
				.andExpect(MockMvcResultMatchers.jsonPath("$.length()").value(1))
				.andExpect(MockMvcResultMatchers.jsonPath("$[0]").value(1L));

		verify(imageDao).searchImages("test", null, null, null);
	}

	@Test
	public void searchImagesBySizeShouldReturnEmpty() throws Exception {
		when(imageDao.searchImages(null, "large", null, null)).thenReturn(new ArrayList<>());

		mockMvc.perform(MockMvcRequestBuilders.get("/images/search")
				.param("size", "large")) // Utilise le paramètre "size"
				.andExpect(MockMvcResultMatchers.status().isNotFound());

		verify(imageDao).searchImages(null, "large", null, null);
	}

	@Test
	public void searchImagesByTypeShouldReturnEmpty() throws Exception {
		when(imageDao.searchImages(null, null, "image/png", null)).thenReturn(new ArrayList<>());

		mockMvc.perform(MockMvcRequestBuilders.get("/images/search")
				.param("type", "image/png"))
				.andExpect(MockMvcResultMatchers.status().isNotFound());

		verify(imageDao).searchImages(null, null, "image/png", null);
	}

	@Test
	public void searchImagesByKeywordsShouldReturnResults() throws Exception {
		Image img = new Image("nature.jpg", new byte[] {}, "image/jpeg", 100, 100, List.of("nature", "forest"));
		img.setId(2L);
		List<Image> result = List.of(img);

		List<String> keywords = List.of("nature", "forest");

		// Suppression du 5ème argument
		when(imageDao.searchImages(null, null, null, keywords)).thenReturn(result);

		mockMvc.perform(MockMvcRequestBuilders.get("/images/search")
				.param("keywords", "nature,forest"))
				.andExpect(MockMvcResultMatchers.status().isOk())
				.andExpect(MockMvcResultMatchers.jsonPath("$.length()").value(1))
				.andExpect(MockMvcResultMatchers.jsonPath("$[0]").value(2L));

		verify(imageDao).searchImages(null, null, null, keywords);
	}

	@Test
	public void addKeywordShouldReturnNotFound() throws Exception {
		when(imageDao.retrieve(999)).thenReturn(Optional.empty());

		this.mockMvc.perform(MockMvcRequestBuilders.put("/images/999/keywords")
				.param("tag", "nature"))
				.andExpect(status().isNotFound());

		verify(imageDao, never()).updateKeywords(any(Image.class));
	}

	@Test
	public void deleteKeywordexistingKeywordshouldCallUpdate() throws Exception {
		Image img = new Image("test.jpg", new byte[] {}, "image/jpeg", 100, 100,
				new ArrayList<>(List.of("nature", "hanoi")));
		img.setId(1L);

		when(imageDao.retrieve(1L)).thenReturn(Optional.of(img));

		mockMvc.perform(MockMvcRequestBuilders
				.delete("/images/1/keywords")
				.param("tag", "nature"))
				.andExpect(MockMvcResultMatchers.status().isNoContent());

		verify(imageDao).updateKeywords(img); // 204 No Content
	}

	@Test
	public void deleteKeywordnonexistentKeywordshouldNotCallUpdate() throws Exception {
		Image img = new Image("test.jpg", new byte[] {}, "image/jpeg", 100, 100,
				new ArrayList<>(List.of("nature", "hanoi")));
		img.setId(1L);

		when(imageDao.retrieve(1L)).thenReturn(Optional.of(img));

		mockMvc.perform(MockMvcRequestBuilders
				.delete("/images/1/keywords")
				.param("tag", "inexistant"))
				.andExpect(MockMvcResultMatchers.status().isBadRequest());

		verify(imageDao, never()).updateKeywords(any()); // 400 Bad Request
	}

	@Test
	public void deleteKeyword_nonexistentImage_shouldNotCallUpdate() throws Exception {
		when(imageDao.retrieve(2L)).thenReturn(Optional.empty());

		mockMvc.perform(MockMvcRequestBuilders
				.delete("/images/2/keywords")
				.param("tag", "nature"))
				.andExpect(MockMvcResultMatchers.status().isNotFound());

		verify(imageDao, never()).updateKeywords(any()); // 404 Not Found
	}

	@Test
	public void renameImageShouldReturnNotFound() throws Exception {
		when(imageDao.retrieve(0)).thenReturn(Optional.empty());

		this.mockMvc.perform(put("/images/0/rename").param("name", "new.jpg"))
				.andExpect(status().isNotFound());

		verify(imageDao).retrieve(0); // 404 Not Found
	}

	@Test
	public void renameImageShouldReturnBadRequest() throws Exception {

		this.mockMvc.perform(put("/images/0/rename").param("name", ""))
				.andExpect(status().isBadRequest());

		verify(imageDao, never()).update(any(), any()); // 400 Bad Requests
	}

	@Test
	public void renameImageShouldReturnSuccess() throws Exception {
		when(imageDao.retrieve(0)).thenReturn(Optional.of(image));

		this.mockMvc.perform(put("/images/0/rename").param("name", "new.jpg"))
				.andExpect(status().isOk());

		verify(imageDao).retrieve(0); // 200
	}

	@Test
	public void addMultipleImagesShouldReturnCreated() throws Exception {
		ClassPathResource jpgResource = new ClassPathResource("/images/test.jpg");
		ClassPathResource pngResource = new ClassPathResource("/images/test.png");

		byte[] jpgBytes = Files.readAllBytes(jpgResource.getFile().toPath());
		byte[] pngBytes = Files.readAllBytes(pngResource.getFile().toPath());

		MockMultipartFile file1 = new MockMultipartFile(
				"files",
				"test.jpg",
				MediaType.IMAGE_JPEG_VALUE,
				jpgBytes);

		MockMultipartFile file2 = new MockMultipartFile(
				"files",
				"test.png",
				MediaType.IMAGE_PNG_VALUE,
				pngBytes);

		this.mockMvc.perform(
				MockMvcRequestBuilders.multipart("/images/multiple")
						.file(file1)
						.file(file2))
				.andExpect(status().isCreated());

		verify(imageDao, times(2)).create(any(Image.class));
	}

	@Test
	public void addMultipleImagesWithOneInvalidFileShouldReturnUnsupportedMediaType() throws Exception {
		ClassPathResource jpgResource = new ClassPathResource("/images/test.jpg");
		byte[] jpgBytes = Files.readAllBytes(jpgResource.getFile().toPath());

		MockMultipartFile validFile = new MockMultipartFile(
				"files",
				"test.jpg",
				MediaType.IMAGE_JPEG_VALUE,
				jpgBytes);

		MockMultipartFile invalidFile = new MockMultipartFile(
				"files",
				"doc.txt",
				"text/plain",
				"dummy".getBytes());

		this.mockMvc.perform(
				MockMvcRequestBuilders.multipart("/images/multiple")
						.file(validFile)
						.file(invalidFile))
				.andExpect(status().isUnsupportedMediaType());

		verify(imageDao, never()).create(any(Image.class));
	}

	@Test
	public void addMultipleImagesWithOnlyInvalidFilesShouldReturnUnsupportedMediaType() throws Exception {
		MockMultipartFile invalidFile1 = new MockMultipartFile(
				"files",
				"doc1.txt",
				"text/plain",
				"not-an-image".getBytes());

		MockMultipartFile invalidFile2 = new MockMultipartFile(
				"files",
				"doc2.pdf",
				"application/pdf",
				"fake-pdf-content".getBytes());

		this.mockMvc.perform(multipart("/images/multiple")
				.file(invalidFile1)
				.file(invalidFile2))
				.andExpect(status().isUnsupportedMediaType());

		verify(imageDao, never()).create(any(Image.class)); // 415 Unsupported Media Type
	}

	@Test
	public void addMultipleImagesShouldReturnInternalServerErrorWhenCreateFails() throws Exception {
		ClassPathResource jpgResource = new ClassPathResource("/images/test.jpg");
		byte[] jpgBytes = Files.readAllBytes(jpgResource.getFile().toPath());

		MockMultipartFile file = new MockMultipartFile(
				"files",
				"test.jpg",
				MediaType.IMAGE_JPEG_VALUE,
				jpgBytes);

		doThrow(new RuntimeException()).when(imageDao).create(any(Image.class));

		this.mockMvc.perform(
				MockMvcRequestBuilders.multipart("/images/multiple")
						.file(file))
				.andExpect(status().isInternalServerError());

		verify(imageDao, times(1)).create(any(Image.class));
	}
}