package edu.sst.independentmakersmarketplace;

import edu.sst.independentmakersmarketplace.dto.ProductCreateRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfileCreateRequest;
import edu.sst.independentmakersmarketplace.repository.ProductRepository;
import edu.sst.independentmakersmarketplace.repository.SellerProfileRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.ObjectMapper;

import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class Lab03ErrorHandlingIntegrationTests {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Autowired
	private ProductRepository productRepository;

	@Autowired
	private SellerProfileRepository sellerProfileRepository;

	@BeforeEach
	void clearDatabase() {
		productRepository.deleteAll();
		sellerProfileRepository.deleteAll();
	}

	@TestConfiguration
	static class FailingControllerConfig {
		@RestController
		static class FailingTestController {
			@GetMapping("/api/test/boom")
			String boom() {
				throw new RuntimeException("SQL secret password leak");
			}
		}
	}

	@Test
	void bodyValidationReturnsErrorResponseWithActualFieldNamesAndSyntheticPatchMapping() throws Exception {
		long sellerId = createSeller("Clay Studio", "clay@example.test", "Makes ceramics", List.of("ceramics"));

		mockMvc.perform(post("/api/profiles")
					.contentType(MediaType.APPLICATION_JSON)
					.content("""
							{"shopName":"A","contactEmail":"bad","shopDescription":"123","makerCategoryTags":["   "]}
							"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.message").value("Validation failed"))
				.andExpect(jsonPath("$.path").value("/api/profiles"))
				.andExpect(jsonPath("$.errors.shopName").exists())
				.andExpect(jsonPath("$.errors.contactEmail").exists())
				.andExpect(jsonPath("$.errors.shopDescription").exists());

		// Synthetic PATCH property shopNameNotNullWhenPresent maps back to shopName.
		mockMvc.perform(patch("/api/profiles/{id}", sellerId)
					.contentType(MediaType.APPLICATION_JSON)
					.content("""
							{"shopName":null}
							"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.path").value("/api/profiles/" + sellerId))
				.andExpect(jsonPath("$.errors.shopName").exists())
				.andExpect(jsonPath("$.errors.shopNameNotNullWhenPresent").doesNotExist());

		// PUT invalid body returns structured 400 and preserves original state.
		mockMvc.perform(put("/api/profiles/{id}", sellerId)
					.contentType(MediaType.APPLICATION_JSON)
					.content("""
							{"shopName":"X","contactEmail":"clay@example.test","shopDescription":"Valid desc","makerCategoryTags":[]}
							"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.shopName").exists());

		mockMvc.perform(get("/api/profiles/{id}", sellerId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.shopName").value("Clay Studio"));
	}

	@Test
	void parameterValidationHandlesIdsTagsAndPaginationWithoutQueryParamsInPath() throws Exception {
		mockMvc.perform(get("/api/profiles/{id}", 0))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.path").value("/api/profiles/0"))
				.andExpect(jsonPath("$.errors.id").exists());

		mockMvc.perform(get("/api/profiles/search").param("tag", "   "))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.path").value("/api/profiles/search"))
				.andExpect(jsonPath("$.errors.tag").exists());

		mockMvc.perform(get("/api/listings/search").param("tag", "t".repeat(41)))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.path").value("/api/listings/search"))
				.andExpect(jsonPath("$.errors.tag").exists());

		mockMvc.perform(get("/api/profiles").param("page", "-1").param("size", "101"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.path").value("/api/profiles"))
				.andExpect(jsonPath("$.errors.page").exists())
				.andExpect(jsonPath("$.errors.size").exists());
	}

	@Test
	void malformedJsonMissingParameterAndTypeMismatchReturnBadRequestErrorResponse() throws Exception {
		mockMvc.perform(post("/api/profiles")
					.contentType(MediaType.APPLICATION_JSON)
					.content("{bad-json"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.path").value("/api/profiles"))
				.andExpect(jsonPath("$.errors").isEmpty());

		mockMvc.perform(get("/api/profiles/search"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.path").value("/api/profiles/search"))
				.andExpect(jsonPath("$.errors.tag").exists());

		mockMvc.perform(get("/api/profiles/{id}", "abc"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.path").value("/api/profiles/abc"))
				.andExpect(jsonPath("$.errors.id").exists());
	}

	@Test
	void domainExceptionsReturnStructuredErrorResponsesWithEmptyErrors() throws Exception {
		long sellerId = createSeller("Clay Studio", "clay@example.test", "Makes ceramics", List.of("ceramics"));

		mockMvc.perform(get("/api/profiles/{id}", 9_999L))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.status").value(404))
				.andExpect(jsonPath("$.path").value("/api/profiles/9999"))
				.andExpect(jsonPath("$.errors").isEmpty());

		mockMvc.perform(get("/api/listings/{id}", 9_999L))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.status").value(404))
				.andExpect(jsonPath("$.path").value("/api/listings/9999"))
				.andExpect(jsonPath("$.errors").isEmpty());

		mockMvc.perform(post("/api/listings")
					.contentType(MediaType.APPLICATION_JSON)
					.content(objectMapper.writeValueAsString(
							new ProductCreateRequest("Orphan mug", "No owner here", List.of(), 9_999L))))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.status").value(404))
				.andExpect(jsonPath("$.path").value("/api/listings"))
				.andExpect(jsonPath("$.errors").isEmpty());

		mockMvc.perform(post("/api/profiles")
					.contentType(MediaType.APPLICATION_JSON)
					.content(objectMapper.writeValueAsString(
							new SellerProfileCreateRequest("Dup", "CLAY@EXAMPLE.TEST", "Duplicate shop", List.of()))))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.status").value(409))
				.andExpect(jsonPath("$.path").value("/api/profiles"))
				.andExpect(jsonPath("$.errors").isEmpty());

		mockMvc.perform(get("/api/listings/by-owner/{ownerId}", sellerId))
				.andExpect(status().isOk());
	}

	@Test
	void catchAllReturnsSanitized500AndPreserves405And415() throws Exception {
		mockMvc.perform(get("/api/test/boom"))
				.andExpect(status().isInternalServerError())
				.andExpect(jsonPath("$.status").value(500))
				.andExpect(jsonPath("$.message").value("Internal server error"))
				.andExpect(jsonPath("$.path").value("/api/test/boom"))
				.andExpect(jsonPath("$.errors").isEmpty());

		mockMvc.perform(delete("/api/profiles"))
				.andExpect(status().isMethodNotAllowed())
				.andExpect(jsonPath("$.status").value(405))
				.andExpect(jsonPath("$.path").value("/api/profiles"))
				.andExpect(jsonPath("$.errors").isEmpty());

		mockMvc.perform(post("/api/profiles")
					.contentType(MediaType.TEXT_PLAIN)
					.content("plain text"))
				.andExpect(status().isUnsupportedMediaType())
				.andExpect(jsonPath("$.status").value(415))
				.andExpect(jsonPath("$.path").value("/api/profiles"))
				.andExpect(jsonPath("$.errors").isEmpty());
	}

	private long createSeller(String name, String email, String desc, List<String> tags) throws Exception {
		MvcResult res = mockMvc.perform(post("/api/profiles")
					.contentType(MediaType.APPLICATION_JSON)
					.content(objectMapper.writeValueAsString(new SellerProfileCreateRequest(name, email, desc, tags))))
				.andExpect(status().isCreated())
				.andReturn();
		return objectMapper.readTree(res.getResponse().getContentAsString()).get("id").longValue();
	}
}
