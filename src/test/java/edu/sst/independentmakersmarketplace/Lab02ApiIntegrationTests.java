package edu.sst.independentmakersmarketplace;

import edu.sst.independentmakersmarketplace.dto.ProductCreateRequest;
import edu.sst.independentmakersmarketplace.dto.ProductReplaceRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfileCreateRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfileReplaceRequest;
import edu.sst.independentmakersmarketplace.repository.ProductRepository;
import edu.sst.independentmakersmarketplace.repository.SellerProfileRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class Lab02ApiIntegrationTests {

	private static final String CLAY_EMAIL = "clay@example.test";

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
	void sampleScenarioCreatesListsFindsSearchesAndReturnsOnlyResponseDtoFields() throws Exception {
		long sellerId = createClayStudio();
		long productId = createTeaMug(sellerId);

		mockMvc.perform(get("/api/profiles"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content.length()").value(1))
				.andExpect(jsonPath("$.page").value(0))
				.andExpect(jsonPath("$.size").value(10))
				.andExpect(jsonPath("$.totalElements").value(1))
				.andExpect(jsonPath("$.totalPages").value(1))
				.andExpect(jsonPath("$.first").value(true))
				.andExpect(jsonPath("$.last").value(true));
		mockMvc.perform(get("/api/listings"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content.length()").value(1))
				.andExpect(jsonPath("$.totalElements").value(1));

		mockMvc.perform(get("/api/profiles/{id}", sellerId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(sellerId))
				.andExpect(jsonPath("$.shopName").value("Clay Studio"))
				.andExpect(jsonPath("$.contactEmail").value(CLAY_EMAIL))
				.andExpect(jsonPath("$.shopDescription").value("Makes ceramic kitchenware"))
				.andExpect(jsonPath("$.makerCategoryTags[0]").value("ceramics"))
				.andExpect(jsonPath("$.products").doesNotExist());

		mockMvc.perform(get("/api/listings/{id}", productId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(productId))
				.andExpect(jsonPath("$.productName").value("Glazed tea mug"))
				.andExpect(jsonPath("$.description").value("Handmade blue stoneware mug"))
				.andExpect(jsonPath("$.categoryTags[0]").value("drinkware"))
				.andExpect(jsonPath("$.ownerId").value(sellerId))
				.andExpect(jsonPath("$.sellerProfile").doesNotExist());

		mockMvc.perform(get("/api/profiles/search").param("tag", "ceramics"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content.length()").value(1))
				.andExpect(jsonPath("$.content[0].id").value(sellerId));
		mockMvc.perform(get("/api/listings/search").param("tag", "drinkware"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content.length()").value(1))
				.andExpect(jsonPath("$.content[0].id").value(productId));
		mockMvc.perform(get("/api/listings/by-owner/{ownerId}", sellerId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content.length()").value(1))
				.andExpect(jsonPath("$.content[0].id").value(productId));
	}

	@Test
	void tagSearchesAreCaseInsensitiveExactAndReturnEmptyArraysForNoMatches() throws Exception {
		long sellerId = createClayStudio();
		createTeaMug(sellerId);

		mockMvc.perform(get("/api/profiles/search").param("tag", "CERAMICS"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content.length()").value(1));
		mockMvc.perform(get("/api/listings/search").param("tag", "DRINKWARE"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content.length()").value(1));

		mockMvc.perform(get("/api/profiles/search").param("tag", "ceramic"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content").isEmpty())
				.andExpect(jsonPath("$.totalElements").value(0))
				.andExpect(jsonPath("$.totalPages").value(0))
				.andExpect(jsonPath("$.first").value(true))
				.andExpect(jsonPath("$.last").value(true));
		mockMvc.perform(get("/api/listings/search").param("tag", "drink"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content").isEmpty())
				.andExpect(jsonPath("$.totalElements").value(0))
				.andExpect(jsonPath("$.totalPages").value(0));
		mockMvc.perform(get("/api/profiles/search").param("tag", "textiles"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content").isEmpty())
				.andExpect(jsonPath("$.totalElements").value(0))
				.andExpect(jsonPath("$.totalPages").value(0));
	}

	@Test
	void profilePutReplacesStatePatchPreservesOtherFieldsAndBothPreserveId() throws Exception {
		long sellerId = createClayStudio();

		SellerProfileReplaceRequest replaceRequest = new SellerProfileReplaceRequest(
				"Wood Works", "wood@example.test", "Hand-carved home goods", List.of("wood", "home"));
		mockMvc.perform(put("/api/profiles/{id}", sellerId)
					.contentType(MediaType.APPLICATION_JSON)
					.content(json(replaceRequest)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(sellerId))
				.andExpect(jsonPath("$.shopName").value("Wood Works"))
				.andExpect(jsonPath("$.contactEmail").value("wood@example.test"))
				.andExpect(jsonPath("$.shopDescription").value("Hand-carved home goods"));

		// Lab 03 PATCH semantics: omitted fields remain unchanged (explicit null is rejected with 400).
		String patchRequest = """
				{"shopName":"Wood Works Collective"}
				""";
		mockMvc.perform(patch("/api/profiles/{id}", sellerId)
					.contentType(MediaType.APPLICATION_JSON)
					.content(patchRequest))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(sellerId))
				.andExpect(jsonPath("$.shopName").value("Wood Works Collective"))
				.andExpect(jsonPath("$.contactEmail").value("wood@example.test"))
				.andExpect(jsonPath("$.shopDescription").value("Hand-carved home goods"))
				.andExpect(jsonPath("$.makerCategoryTags.length()").value(2));
	}

	@Test
	void profilePutRequiresCompleteStatePatchCanClearTagsAndEmailConflictsOnReplace() throws Exception {
		long clayStudioId = createClayStudio();
		long secondSellerId = createSeller("Textile Studio", "textile@example.test", "Woven home decor", List.of("textiles"));

		String incompleteReplaceRequest = """
				{"shopName":"Incomplete Studio","contactEmail":"incomplete@example.test","shopDescription":"Missing tags"}
				""";
		mockMvc.perform(put("/api/profiles/{id}", clayStudioId)
					.contentType(MediaType.APPLICATION_JSON)
					.content(incompleteReplaceRequest))
				.andExpect(status().isBadRequest());

		mockMvc.perform(patch("/api/profiles/{id}", clayStudioId)
					.contentType(MediaType.APPLICATION_JSON)
					.content("""
							{"makerCategoryTags":[]}
							"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(clayStudioId))
				.andExpect(jsonPath("$.shopName").value("Clay Studio"))
				.andExpect(jsonPath("$.makerCategoryTags").isEmpty());

		SellerProfileReplaceRequest conflictingReplaceRequest = new SellerProfileReplaceRequest(
				"Conflicting Studio", "TEXTILE@EXAMPLE.TEST", "Should not replace", List.of("textiles"));
		mockMvc.perform(put("/api/profiles/{id}", clayStudioId)
					.contentType(MediaType.APPLICATION_JSON)
					.content(json(conflictingReplaceRequest)))
				.andExpect(status().isConflict());

		mockMvc.perform(get("/api/profiles/{id}", secondSellerId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.contactEmail").value("textile@example.test"));
	}

	@Test
	void productPutReplacesStatePatchPreservesOtherFieldsAndBothPreserveId() throws Exception {
		long sellerId = createClayStudio();
		long productId = createTeaMug(sellerId);

		ProductReplaceRequest replaceRequest = new ProductReplaceRequest(
				"Carved serving board", "Walnut serving board", List.of("kitchen"), sellerId);
		mockMvc.perform(put("/api/listings/{id}", productId)
					.contentType(MediaType.APPLICATION_JSON)
					.content(json(replaceRequest)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(productId))
				.andExpect(jsonPath("$.productName").value("Carved serving board"))
				.andExpect(jsonPath("$.description").value("Walnut serving board"))
				.andExpect(jsonPath("$.ownerId").value(sellerId));

		// Lab 03 PATCH semantics: omitted fields remain unchanged (explicit null is rejected with 400).
		String patchRequest = """
				{"description":"Oiled walnut serving board"}
				""";
		mockMvc.perform(patch("/api/listings/{id}", productId)
					.contentType(MediaType.APPLICATION_JSON)
					.content(patchRequest))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(productId))
				.andExpect(jsonPath("$.productName").value("Carved serving board"))
				.andExpect(jsonPath("$.description").value("Oiled walnut serving board"))
				.andExpect(jsonPath("$.categoryTags[0]").value("kitchen"))
				.andExpect(jsonPath("$.ownerId").value(sellerId));
	}

	@Test
	void invalidInputReturnsBadRequest() throws Exception {
		SellerProfileCreateRequest invalidRequest = new SellerProfileCreateRequest(
				"", "not-an-email", "", List.of(""));

		mockMvc.perform(post("/api/profiles")
					.contentType(MediaType.APPLICATION_JSON)
					.content(json(invalidRequest)))
				.andExpect(status().isBadRequest());
	}

	@Test
	void missingProfileAndProductReturnNotFound() throws Exception {
		mockMvc.perform(get("/api/profiles/{id}", 9_999L))
				.andExpect(status().isNotFound());
		mockMvc.perform(get("/api/listings/{id}", 9_999L))
				.andExpect(status().isNotFound());
	}

	@Test
	void duplicateContactEmailReturnsConflictCaseInsensitively() throws Exception {
		createClayStudio();
		SellerProfileCreateRequest duplicateRequest = new SellerProfileCreateRequest(
				"Another Clay Studio", "CLAY@EXAMPLE.TEST", "Ceramic art", List.of("ceramics"));

		mockMvc.perform(post("/api/profiles")
					.contentType(MediaType.APPLICATION_JSON)
					.content(json(duplicateRequest)))
				.andExpect(status().isConflict());
	}

	@Test
	void productCreationAndOwnerLookupReturnNotFoundForUnknownOwner() throws Exception {
		ProductCreateRequest unknownOwnerProduct = new ProductCreateRequest(
				"Orphan mug", "Has no seller", List.of("drinkware"), 9_999L);

		mockMvc.perform(post("/api/listings")
					.contentType(MediaType.APPLICATION_JSON)
					.content(json(unknownOwnerProduct)))
				.andExpect(status().isNotFound());
		mockMvc.perform(get("/api/listings/by-owner/{ownerId}", 9_999L))
				.andExpect(status().isNotFound());
	}

	@Test
	void productReplaceRejectsAnUnknownOwner() throws Exception {
		long sellerId = createClayStudio();
		long productId = createTeaMug(sellerId);
		ProductReplaceRequest unknownOwnerReplaceRequest = new ProductReplaceRequest(
				"Glazed tea mug", "Handmade blue stoneware mug", List.of("drinkware"), 9_999L);

		mockMvc.perform(put("/api/listings/{id}", productId)
					.contentType(MediaType.APPLICATION_JSON)
					.content(json(unknownOwnerReplaceRequest)))
				.andExpect(status().isNotFound());
	}

	@Test
	void productPatchCanReassignAnExistingOwnerClearTagsAndRejectAnUnknownOwner() throws Exception {
		long originalOwnerId = createClayStudio();
		long newOwnerId = createSeller("Textile Studio", "textile@example.test", "Woven home decor", List.of("textiles"));
		long productId = createTeaMug(originalOwnerId);

		String reassignAndClearTagsRequest = """
				{"categoryTags":[],"ownerId":%d}
				""".formatted(newOwnerId);
		mockMvc.perform(patch("/api/listings/{id}", productId)
					.contentType(MediaType.APPLICATION_JSON)
					.content(reassignAndClearTagsRequest))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(productId))
				.andExpect(jsonPath("$.productName").value("Glazed tea mug"))
				.andExpect(jsonPath("$.description").value("Handmade blue stoneware mug"))
				.andExpect(jsonPath("$.ownerId").value(newOwnerId))
				.andExpect(jsonPath("$.categoryTags").isEmpty());

		String unknownOwnerRequest = """
				{"ownerId":9999}
				""";
		mockMvc.perform(patch("/api/listings/{id}", productId)
					.contentType(MediaType.APPLICATION_JSON)
					.content(unknownOwnerRequest))
				.andExpect(status().isNotFound());
	}

	private long createClayStudio() throws Exception {
		SellerProfileCreateRequest request = new SellerProfileCreateRequest(
				"Clay Studio", CLAY_EMAIL, "Makes ceramic kitchenware", List.of("ceramics"));
		MvcResult result = mockMvc.perform(post("/api/profiles")
					.contentType(MediaType.APPLICATION_JSON)
					.content(json(request)))
				.andExpect(status().isCreated())
				.andReturn();
		return responseId(result);
	}

	private long createSeller(String shopName, String contactEmail, String shopDescription, List<String> tags) throws Exception {
		SellerProfileCreateRequest request = new SellerProfileCreateRequest(shopName, contactEmail, shopDescription, tags);
		MvcResult result = mockMvc.perform(post("/api/profiles")
					.contentType(MediaType.APPLICATION_JSON)
					.content(json(request)))
				.andExpect(status().isCreated())
				.andReturn();
		return responseId(result);
	}

	private long createTeaMug(long ownerId) throws Exception {
		ProductCreateRequest request = new ProductCreateRequest(
				"Glazed tea mug", "Handmade blue stoneware mug", List.of("drinkware"), ownerId);
		MvcResult result = mockMvc.perform(post("/api/listings")
					.contentType(MediaType.APPLICATION_JSON)
					.content(json(request)))
				.andExpect(status().isCreated())
				.andReturn();
		return responseId(result);
	}

	private long responseId(MvcResult result) throws Exception {
		JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());
		return response.get("id").longValue();
	}

	private String json(Object value) throws Exception {
		return objectMapper.writeValueAsString(value);
	}
}
