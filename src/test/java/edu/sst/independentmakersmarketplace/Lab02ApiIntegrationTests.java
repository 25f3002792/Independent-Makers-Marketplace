package edu.sst.independentmakersmarketplace;

import edu.sst.independentmakersmarketplace.dto.ProductCreateRequest;
import edu.sst.independentmakersmarketplace.dto.ProductPatchRequest;
import edu.sst.independentmakersmarketplace.dto.ProductReplaceRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfileCreateRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfilePatchRequest;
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

import java.util.Set;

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
				.andExpect(jsonPath("$.length()").value(1));
		mockMvc.perform(get("/api/listings"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(1));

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
				.andExpect(jsonPath("$.length()").value(1))
				.andExpect(jsonPath("$[0].id").value(sellerId));
		mockMvc.perform(get("/api/listings/search").param("tag", "drinkware"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(1))
				.andExpect(jsonPath("$[0].id").value(productId));
		mockMvc.perform(get("/api/listings/by-owner/{ownerId}", sellerId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(1))
				.andExpect(jsonPath("$[0].id").value(productId));
	}

	@Test
	void tagSearchesAreCaseInsensitiveExactAndReturnEmptyArraysForNoMatches() throws Exception {
		long sellerId = createClayStudio();
		createTeaMug(sellerId);

		mockMvc.perform(get("/api/profiles/search").param("tag", "CERAMICS"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(1));
		mockMvc.perform(get("/api/listings/search").param("tag", "DRINKWARE"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(1));

		mockMvc.perform(get("/api/profiles/search").param("tag", "ceramic"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$").isEmpty());
		mockMvc.perform(get("/api/listings/search").param("tag", "drink"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$").isEmpty());
		mockMvc.perform(get("/api/profiles/search").param("tag", "textiles"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$").isEmpty());
	}

	@Test
	void profilePutReplacesStatePatchPreservesOtherFieldsAndBothPreserveId() throws Exception {
		long sellerId = createClayStudio();

		SellerProfileReplaceRequest replaceRequest = new SellerProfileReplaceRequest(
				"Wood Works", "wood@example.test", "Hand-carved home goods", Set.of("wood", "home"));
		mockMvc.perform(put("/api/profiles/{id}", sellerId)
					.contentType(MediaType.APPLICATION_JSON)
					.content(json(replaceRequest)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(sellerId))
				.andExpect(jsonPath("$.shopName").value("Wood Works"))
				.andExpect(jsonPath("$.contactEmail").value("wood@example.test"))
				.andExpect(jsonPath("$.shopDescription").value("Hand-carved home goods"));

		SellerProfilePatchRequest patchRequest = new SellerProfilePatchRequest(
				"Wood Works Collective", null, null, null);
		mockMvc.perform(patch("/api/profiles/{id}", sellerId)
					.contentType(MediaType.APPLICATION_JSON)
					.content(json(patchRequest)))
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
		long secondSellerId = createSeller("Textile Studio", "textile@example.test", "Woven home decor", Set.of("textiles"));

		String incompleteReplaceRequest = """
				{"shopName":"Incomplete Studio","contactEmail":"incomplete@example.test","shopDescription":"Missing tags"}
				""";
		mockMvc.perform(put("/api/profiles/{id}", clayStudioId)
					.contentType(MediaType.APPLICATION_JSON)
					.content(incompleteReplaceRequest))
				.andExpect(status().isBadRequest());

		SellerProfilePatchRequest clearTagsRequest = new SellerProfilePatchRequest(null, null, null, Set.of());
		mockMvc.perform(patch("/api/profiles/{id}", clayStudioId)
					.contentType(MediaType.APPLICATION_JSON)
					.content(json(clearTagsRequest)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(clayStudioId))
				.andExpect(jsonPath("$.shopName").value("Clay Studio"))
				.andExpect(jsonPath("$.makerCategoryTags").isEmpty());

		SellerProfileReplaceRequest conflictingReplaceRequest = new SellerProfileReplaceRequest(
				"Conflicting Studio", "TEXTILE@EXAMPLE.TEST", "Should not replace", Set.of("textiles"));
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
				"Carved serving board", "Walnut serving board", Set.of("kitchen"), sellerId);
		mockMvc.perform(put("/api/listings/{id}", productId)
					.contentType(MediaType.APPLICATION_JSON)
					.content(json(replaceRequest)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(productId))
				.andExpect(jsonPath("$.productName").value("Carved serving board"))
				.andExpect(jsonPath("$.description").value("Walnut serving board"))
				.andExpect(jsonPath("$.ownerId").value(sellerId));

		ProductPatchRequest patchRequest = new ProductPatchRequest(null, "Oiled walnut serving board", null, null);
		mockMvc.perform(patch("/api/listings/{id}", productId)
					.contentType(MediaType.APPLICATION_JSON)
					.content(json(patchRequest)))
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
				"", "not-an-email", "", Set.of(""));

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
				"Another Clay Studio", "CLAY@EXAMPLE.TEST", "Ceramic art", Set.of("ceramics"));

		mockMvc.perform(post("/api/profiles")
					.contentType(MediaType.APPLICATION_JSON)
					.content(json(duplicateRequest)))
				.andExpect(status().isConflict());
	}

	@Test
	void productCreationAndOwnerLookupReturnNotFoundForUnknownOwner() throws Exception {
		ProductCreateRequest unknownOwnerProduct = new ProductCreateRequest(
				"Orphan mug", "Has no seller", Set.of("drinkware"), 9_999L);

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
				"Glazed tea mug", "Handmade blue stoneware mug", Set.of("drinkware"), 9_999L);

		mockMvc.perform(put("/api/listings/{id}", productId)
					.contentType(MediaType.APPLICATION_JSON)
					.content(json(unknownOwnerReplaceRequest)))
				.andExpect(status().isNotFound());
	}

	@Test
	void productPatchCanReassignAnExistingOwnerClearTagsAndRejectAnUnknownOwner() throws Exception {
		long originalOwnerId = createClayStudio();
		long newOwnerId = createSeller("Textile Studio", "textile@example.test", "Woven home decor", Set.of("textiles"));
		long productId = createTeaMug(originalOwnerId);

		ProductPatchRequest reassignAndClearTagsRequest = new ProductPatchRequest(null, null, Set.of(), newOwnerId);
		mockMvc.perform(patch("/api/listings/{id}", productId)
					.contentType(MediaType.APPLICATION_JSON)
					.content(json(reassignAndClearTagsRequest)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(productId))
				.andExpect(jsonPath("$.productName").value("Glazed tea mug"))
				.andExpect(jsonPath("$.description").value("Handmade blue stoneware mug"))
				.andExpect(jsonPath("$.ownerId").value(newOwnerId))
				.andExpect(jsonPath("$.categoryTags").isEmpty());

		ProductPatchRequest unknownOwnerRequest = new ProductPatchRequest(null, null, null, 9_999L);
		mockMvc.perform(patch("/api/listings/{id}", productId)
					.contentType(MediaType.APPLICATION_JSON)
					.content(json(unknownOwnerRequest)))
				.andExpect(status().isNotFound());
	}

	private long createClayStudio() throws Exception {
		SellerProfileCreateRequest request = new SellerProfileCreateRequest(
				"Clay Studio", CLAY_EMAIL, "Makes ceramic kitchenware", Set.of("ceramics"));
		MvcResult result = mockMvc.perform(post("/api/profiles")
					.contentType(MediaType.APPLICATION_JSON)
					.content(json(request)))
				.andExpect(status().isCreated())
				.andReturn();
		return responseId(result);
	}

	private long createSeller(String shopName, String contactEmail, String shopDescription, Set<String> tags) throws Exception {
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
				"Glazed tea mug", "Handmade blue stoneware mug", Set.of("drinkware"), ownerId);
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
