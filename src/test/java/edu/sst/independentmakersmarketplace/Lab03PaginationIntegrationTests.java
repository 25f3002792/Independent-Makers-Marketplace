package edu.sst.independentmakersmarketplace;

import edu.sst.independentmakersmarketplace.dto.ProductCreateRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfileCreateRequest;
import edu.sst.independentmakersmarketplace.repository.ProductRepository;
import edu.sst.independentmakersmarketplace.repository.SellerProfileRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.ObjectMapper;

import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class Lab03PaginationIntegrationTests {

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

	@Test
	void emptyResultsHaveAccurateMetadataAcrossEndpoints() throws Exception {
		long ownerId = createSeller("Empty Owner", "empty@example.test", "Has no listings", List.of("none"));

		for (String path : List.of(
				"/api/profiles/search?tag=missing",
				"/api/listings",
				"/api/listings/search?tag=missing",
				"/api/listings/by-owner/" + ownerId)) {
			mockMvc.perform(get(path))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.content").isEmpty())
					.andExpect(jsonPath("$.page").value(0))
					.andExpect(jsonPath("$.size").value(10))
					.andExpect(jsonPath("$.totalElements").value(0))
					.andExpect(jsonPath("$.totalPages").value(0))
					.andExpect(jsonPath("$.first").value(true))
					.andExpect(jsonPath("$.last").value(true));
		}

		// Out-of-range page on empty result set still reports first=true and last=true.
		mockMvc.perform(get("/api/listings").param("page", "3").param("size", "5"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content").isEmpty())
				.andExpect(jsonPath("$.page").value(3))
				.andExpect(jsonPath("$.size").value(5))
				.andExpect(jsonPath("$.totalElements").value(0))
				.andExpect(jsonPath("$.totalPages").value(0))
				.andExpect(jsonPath("$.first").value(true))
				.andExpect(jsonPath("$.last").value(true));
	}

	@Test
	void paginatesSellersAndProductsOrderedByIdAscendingWithDistinctTagCounts() throws Exception {
		long s1 = createSeller("Studio 1", "s1@example.test", "First studio", List.of("clay", "home"));
		long s2 = createSeller("Studio 2", "s2@example.test", "Second studio", List.of("CLAY", "gifts"));
		long s3 = createSeller("Studio 3", "s3@example.test", "Third studio", List.of("clay"));

		long p1 = createProduct("Item 1", "First item", List.of("mug", "blue"), s1);
		long p2 = createProduct("Item 2", "Second item", List.of("MUG", "blue"), s1);
		long p3 = createProduct("Item 3", "Third item", List.of("mug"), s1);
		createProduct("Item 4", "Fourth item", List.of("vase"), s2);

		// GET /api/profiles
		mockMvc.perform(get("/api/profiles").param("page", "0").param("size", "2"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content.length()").value(2))
				.andExpect(jsonPath("$.content[0].id").value(s1))
				.andExpect(jsonPath("$.content[1].id").value(s2))
				.andExpect(jsonPath("$.page").value(0))
				.andExpect(jsonPath("$.size").value(2))
				.andExpect(jsonPath("$.totalElements").value(3))
				.andExpect(jsonPath("$.totalPages").value(2))
				.andExpect(jsonPath("$.first").value(true))
				.andExpect(jsonPath("$.last").value(false));

		mockMvc.perform(get("/api/profiles").param("page", "1").param("size", "2"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content.length()").value(1))
				.andExpect(jsonPath("$.content[0].id").value(s3))
				.andExpect(jsonPath("$.first").value(false))
				.andExpect(jsonPath("$.last").value(true));

		// Out-of-range page on non-empty result set
		mockMvc.perform(get("/api/profiles").param("page", "5").param("size", "2"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content").isEmpty())
				.andExpect(jsonPath("$.page").value(5))
				.andExpect(jsonPath("$.size").value(2))
				.andExpect(jsonPath("$.totalElements").value(3))
				.andExpect(jsonPath("$.totalPages").value(2))
				.andExpect(jsonPath("$.first").value(false))
				.andExpect(jsonPath("$.last").value(true));

		// GET /api/profiles/search (case-insensitive + distinct count)
		mockMvc.perform(get("/api/profiles/search").param("tag", "CLAY").param("page", "0").param("size", "2"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content.length()").value(2))
				.andExpect(jsonPath("$.content[0].id").value(s1))
				.andExpect(jsonPath("$.content[1].id").value(s2))
				.andExpect(jsonPath("$.totalElements").value(3))
				.andExpect(jsonPath("$.totalPages").value(2));

		// GET /api/listings
		mockMvc.perform(get("/api/listings").param("page", "0").param("size", "2"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content.length()").value(2))
				.andExpect(jsonPath("$.content[0].id").value(p1))
				.andExpect(jsonPath("$.content[1].id").value(p2))
				.andExpect(jsonPath("$.totalElements").value(4))
				.andExpect(jsonPath("$.totalPages").value(2));

		// GET /api/listings/search (case-insensitive + distinct count)
		mockMvc.perform(get("/api/listings/search").param("tag", "mug").param("page", "0").param("size", "2"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content.length()").value(2))
				.andExpect(jsonPath("$.content[0].id").value(p1))
				.andExpect(jsonPath("$.content[1].id").value(p2))
				.andExpect(jsonPath("$.totalElements").value(3))
				.andExpect(jsonPath("$.totalPages").value(2));

		// GET /api/listings/by-owner/{ownerId}
		mockMvc.perform(get("/api/listings/by-owner/{ownerId}", s1).param("page", "1").param("size", "2"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content.length()").value(1))
				.andExpect(jsonPath("$.content[0].id").value(p3))
				.andExpect(jsonPath("$.totalElements").value(3))
				.andExpect(jsonPath("$.totalPages").value(2))
				.andExpect(jsonPath("$.first").value(false))
				.andExpect(jsonPath("$.last").value(true));

		// Nonexistent owner returns 404 even with pagination params
		mockMvc.perform(get("/api/listings/by-owner/{ownerId}", 9_999L).param("page", "0").param("size", "5"))
				.andExpect(status().isNotFound());
	}

	@Test
	void invalidPaginationParametersReturnBadRequestOnAllFiveEndpoints() throws Exception {
		long ownerId = createSeller("Clay Studio", "clay@example.test", "Makes ceramics", List.of("ceramics"));

		for (String path : List.of(
				"/api/profiles",
				"/api/profiles/search?tag=ceramics",
				"/api/listings",
				"/api/listings/search?tag=mug",
				"/api/listings/by-owner/" + ownerId)) {
			mockMvc.perform(get(path).param("page", "-1").param("size", "10")).andExpect(status().isBadRequest());
			mockMvc.perform(get(path).param("page", "0").param("size", "0")).andExpect(status().isBadRequest());
			mockMvc.perform(get(path).param("page", "0").param("size", "101")).andExpect(status().isBadRequest());
		}
	}

	private long createSeller(String name, String email, String desc, List<String> tags) throws Exception {
		MvcResult res = mockMvc.perform(post("/api/profiles")
					.contentType(MediaType.APPLICATION_JSON)
					.content(objectMapper.writeValueAsString(new SellerProfileCreateRequest(name, email, desc, tags))))
				.andExpect(status().isCreated())
				.andReturn();
		return objectMapper.readTree(res.getResponse().getContentAsString()).get("id").longValue();
	}

	private long createProduct(String name, String desc, List<String> tags, long ownerId) throws Exception {
		MvcResult res = mockMvc.perform(post("/api/listings")
					.contentType(MediaType.APPLICATION_JSON)
					.content(objectMapper.writeValueAsString(new ProductCreateRequest(name, desc, tags, ownerId))))
				.andExpect(status().isCreated())
				.andReturn();
		return objectMapper.readTree(res.getResponse().getContentAsString()).get("id").longValue();
	}
}
