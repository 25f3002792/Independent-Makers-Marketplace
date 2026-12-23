package edu.sst.independentmakersmarketplace;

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
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.Collections;
import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class Lab03RequestValidationIntegrationTests {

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
	void sellerCreateAndReplaceValidateTrimmedNameLengths() throws Exception {
		String validMin = sellerJson("  Ab  ", "min@example.test", "Valid shop", List.of("clay"));
		long sellerId = createSellerAndReturnId(validMin);

		String validMax = sellerJson("  " + "A".repeat(100) + "  ", "max@example.test", "Valid shop", List.of("clay"));
		mockMvc.perform(post("/api/profiles").contentType(MediaType.APPLICATION_JSON).content(validMax))
				.andExpect(status().isCreated());

		String tooShort = sellerJson("A", "short@example.test", "Valid shop", List.of("clay"));
		String tooShortTrimmed = sellerJson("  A  ", "short2@example.test", "Valid shop", List.of("clay"));
		String whitespace = sellerJson("   ", "ws@example.test", "Valid shop", List.of("clay"));
		String tooLong = sellerJson("A".repeat(101), "long@example.test", "Valid shop", List.of("clay"));

		for (String body : List.of(tooShort, tooShortTrimmed, whitespace, tooLong)) {
			mockMvc.perform(post("/api/profiles").contentType(MediaType.APPLICATION_JSON).content(body))
					.andExpect(status().isBadRequest());
			mockMvc.perform(put("/api/profiles/{id}", sellerId).contentType(MediaType.APPLICATION_JSON).content(body))
					.andExpect(status().isBadRequest());
		}
	}

	@Test
	void sellerCreateAndReplaceValidateDescriptionAndEmailConstraints() throws Exception {
		String validEmail254 = buildEmailOfLength(254);
		String invalidEmail255 = buildEmailOfLength(255);

		long sellerId = createSellerAndReturnId(
				sellerJson("Clay Studio", validEmail254, "  12345  ", List.of("ceramics")));

		String validMaxDesc = sellerJson(
				"Wood Studio", "wood@example.test", "  " + "D".repeat(1000) + "  ", List.of("wood"));
		mockMvc.perform(post("/api/profiles").contentType(MediaType.APPLICATION_JSON).content(validMaxDesc))
				.andExpect(status().isCreated());

		String descTooShort = sellerJson("Shop", "a@example.test", "  1234  ", List.of());
		String descWhitespace = sellerJson("Shop", "b@example.test", "     ", List.of());
		String descTooLong = sellerJson("Shop", "c@example.test", "D".repeat(1001), List.of());
		String emailInvalid = sellerJson("Shop", "not-an-email", "Valid description", List.of());
		String emailTooLong = sellerJson("Shop", invalidEmail255, "Valid description", List.of());
		String emailBlank = sellerJson("Shop", "   ", "Valid description", List.of());

		for (String body : List.of(descTooShort, descWhitespace, descTooLong, emailInvalid, emailTooLong, emailBlank)) {
			mockMvc.perform(post("/api/profiles").contentType(MediaType.APPLICATION_JSON).content(body))
					.andExpect(status().isBadRequest());
			mockMvc.perform(put("/api/profiles/{id}", sellerId).contentType(MediaType.APPLICATION_JSON).content(body))
					.andExpect(status().isBadRequest());
		}
	}

	@Test
	void sellerCreateAndReplaceRejectMissingAndExplicitNullFields() throws Exception {
		long sellerId = createSellerAndReturnId(
				sellerJson("Clay Studio", "clay@example.test", "Makes ceramics", List.of("ceramics")));

		String missingFields = """
				{"shopName":"Clay Studio"}
				""";
		String nullName = """
				{"shopName":null,"contactEmail":"n@example.test","shopDescription":"Valid description","makerCategoryTags":[]}
				""";
		String nullEmail = """
				{"shopName":"Valid","contactEmail":null,"shopDescription":"Valid description","makerCategoryTags":[]}
				""";
		String nullDesc = """
				{"shopName":"Valid","contactEmail":"n@example.test","shopDescription":null,"makerCategoryTags":[]}
				""";
		String nullTags = """
				{"shopName":"Valid","contactEmail":"n@example.test","shopDescription":"Valid description","makerCategoryTags":null}
				""";

		for (String body : List.of(missingFields, nullName, nullEmail, nullDesc, nullTags)) {
			mockMvc.perform(post("/api/profiles").contentType(MediaType.APPLICATION_JSON).content(body))
					.andExpect(status().isBadRequest());
			mockMvc.perform(put("/api/profiles/{id}", sellerId).contentType(MediaType.APPLICATION_JSON).content(body))
					.andExpect(status().isBadRequest());
		}
	}

	@Test
	void tagValidationEnforcesCountBeforeDeduplicationNullBlankAndTrimmedLength() throws Exception {
		long sellerId = createSellerAndReturnId(
				sellerJson("Clay Studio", "clay@example.test", "Makes ceramics", Collections.nCopies(10, "ceramics")));

		String elevenDistinct = sellerJson("Shop", "t1@example.test", "Valid description",
				List.of("t1", "t2", "t3", "t4", "t5", "t6", "t7", "t8", "t9", "t10", "t11"));
		String elevenDuplicates = sellerJson("Shop", "t2@example.test", "Valid description",
				Collections.nCopies(11, "same"));
		String nullTag = """
				{"shopName":"Shop","contactEmail":"t3@example.test","shopDescription":"Valid description","makerCategoryTags":["clay",null]}
				""";
		String blankTag = sellerJson("Shop", "t4@example.test", "Valid description", List.of("   "));
		String tooLongTag = sellerJson("Shop", "t5@example.test", "Valid description", List.of("x".repeat(41)));
		String validPaddedTag40 = sellerJson("Shop Ok", "t6@example.test", "Valid description",
				List.of("  " + "x".repeat(40) + "  "));

		mockMvc.perform(post("/api/profiles").contentType(MediaType.APPLICATION_JSON).content(validPaddedTag40))
				.andExpect(status().isCreated());

		for (String body : List.of(elevenDistinct, elevenDuplicates, nullTag, blankTag, tooLongTag)) {
			mockMvc.perform(post("/api/profiles").contentType(MediaType.APPLICATION_JSON).content(body))
					.andExpect(status().isBadRequest());
			mockMvc.perform(put("/api/profiles/{id}", sellerId).contentType(MediaType.APPLICATION_JSON).content(body))
					.andExpect(status().isBadRequest());
		}

		// Verify the same duplicate/length/null rules apply to product categoryTags.
		String productElevenDuplicates = productJson("Mug", "Handmade mug",
				Collections.nCopies(11, "drinkware"), sellerId);
		String productNullTag = """
				{"productName":"Mug","description":"Handmade mug","categoryTags":[null],"ownerId":%d}
				""".formatted(sellerId);
		String productBlankTag = productJson("Mug", "Handmade mug", List.of("   "), sellerId);
		String productTooLongTag = productJson("Mug", "Handmade mug", List.of("y".repeat(41)), sellerId);

		for (String body : List.of(productElevenDuplicates, productNullTag, productBlankTag, productTooLongTag)) {
			mockMvc.perform(post("/api/listings").contentType(MediaType.APPLICATION_JSON).content(body))
					.andExpect(status().isBadRequest());
		}
	}

	@Test
	void productCreateAndReplaceValidateNamesDescriptionsAndOwnerId() throws Exception {
		long sellerId = createSellerAndReturnId(
				sellerJson("Clay Studio", "clay@example.test", "Makes ceramics", List.of("ceramics")));
		long productId = createProductAndReturnId(
				productJson("  Ab  ", "  12345  ", List.of("drinkware"), sellerId));

		String missingOwner = """
				{"productName":"Tea mug","description":"Handmade mug","categoryTags":[]}
				""";
		String nullOwner = """
				{"productName":"Tea mug","description":"Handmade mug","categoryTags":[],"ownerId":null}
				""";
		String zeroOwner = productJson("Tea mug", "Handmade mug", List.of(), 0L);
		String negativeOwner = productJson("Tea mug", "Handmade mug", List.of(), -5L);
		String nameTooShort = productJson(" A ", "Handmade mug", List.of(), sellerId);
		String nameTooLong = productJson("A".repeat(101), "Handmade mug", List.of(), sellerId);
		String descTooShort = productJson("Tea mug", " 1234 ", List.of(), sellerId);
		String descTooLong = productJson("Tea mug", "D".repeat(1001), List.of(), sellerId);

		for (String body : List.of(missingOwner, nullOwner, zeroOwner, negativeOwner,
				nameTooShort, nameTooLong, descTooShort, descTooLong)) {
			mockMvc.perform(post("/api/listings").contentType(MediaType.APPLICATION_JSON).content(body))
					.andExpect(status().isBadRequest());
			mockMvc.perform(put("/api/listings/{id}", productId).contentType(MediaType.APPLICATION_JSON).content(body))
					.andExpect(status().isBadRequest());
		}
	}

	@Test
	void sellerPatchSupportsEmptyObjectOmittedFieldsEmptyTagsAndRejectsExplicitNullAndInvalidValuesWithoutMutating()
			throws Exception {
		long sellerId = createSellerAndReturnId(
				sellerJson("Clay Studio", "clay@example.test", "Makes ceramics", List.of("ceramics")));

		// Empty object is a valid no-op.
		mockMvc.perform(patch("/api/profiles/{id}", sellerId)
					.contentType(MediaType.APPLICATION_JSON)
					.content("{}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.shopName").value("Clay Studio"))
				.andExpect(jsonPath("$.contactEmail").value("clay@example.test"))
				.andExpect(jsonPath("$.shopDescription").value("Makes ceramics"))
				.andExpect(jsonPath("$.makerCategoryTags[0]").value("ceramics"));

		// Valid padded name update leaves omitted fields unchanged.
		mockMvc.perform(patch("/api/profiles/{id}", sellerId)
					.contentType(MediaType.APPLICATION_JSON)
					.content("""
							{"shopName":" Handmade Studio "}
							"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.shopName").value(" Handmade Studio "))
				.andExpect(jsonPath("$.contactEmail").value("clay@example.test"))
				.andExpect(jsonPath("$.shopDescription").value("Makes ceramics"));

		// Invalid PATCH payloads (explicit nulls, blanks, lengths, tags) must return 400.
		List<String> invalidPatches = List.of(
				"""
				{"shopName":null}
				""",
				"""
				{"contactEmail":null}
				""",
				"""
				{"shopDescription":null}
				""",
				"""
				{"makerCategoryTags":null}
				""",
				"""
				{"shopName":"   "}
				""",
				"""
				{"shopName":"A"}
				""",
				"""
				{"shopName":" A "}
				""",
				"""
				{"contactEmail":""}
				""",
				"""
				{"contactEmail":"   "}
				""",
				"""
				{"contactEmail":"bad-email"}
				""",
				"""
				{"shopDescription":" 1234 "}
				""",
				"""
				{"makerCategoryTags":["   "]}
				""",
				"""
				{"makerCategoryTags":[null]}
				""");

		for (String body : invalidPatches) {
			mockMvc.perform(patch("/api/profiles/{id}", sellerId)
						.contentType(MediaType.APPLICATION_JSON)
						.content(body))
					.andExpect(status().isBadRequest());
		}

		// Verify stored state was not mutated by any failed PATCH.
		mockMvc.perform(get("/api/profiles/{id}", sellerId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.shopName").value(" Handmade Studio "))
				.andExpect(jsonPath("$.contactEmail").value("clay@example.test"))
				.andExpect(jsonPath("$.shopDescription").value("Makes ceramics"))
				.andExpect(jsonPath("$.makerCategoryTags[0]").value("ceramics"));

		// Empty array clears tags.
		mockMvc.perform(patch("/api/profiles/{id}", sellerId)
					.contentType(MediaType.APPLICATION_JSON)
					.content("""
							{"makerCategoryTags":[]}
							"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.makerCategoryTags").isEmpty());
	}

	@Test
	void productPatchSupportsEmptyObjectOmittedFieldsEmptyTagsAndRejectsExplicitNullAndInvalidValuesWithoutMutating()
			throws Exception {
		long sellerId = createSellerAndReturnId(
				sellerJson("Clay Studio", "clay@example.test", "Makes ceramics", List.of("ceramics")));
		long productId = createProductAndReturnId(
				productJson("Glazed tea mug", "Handmade blue stoneware mug", List.of("drinkware"), sellerId));

		// Empty object is a valid no-op.
		mockMvc.perform(patch("/api/listings/{id}", productId)
					.contentType(MediaType.APPLICATION_JSON)
					.content("{}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.productName").value("Glazed tea mug"))
				.andExpect(jsonPath("$.description").value("Handmade blue stoneware mug"))
				.andExpect(jsonPath("$.ownerId").value(sellerId));

		List<String> invalidPatches = List.of(
				"""
				{"productName":null}
				""",
				"""
				{"description":null}
				""",
				"""
				{"categoryTags":null}
				""",
				"""
				{"ownerId":null}
				""",
				"""
				{"ownerId":0}
				""",
				"""
				{"ownerId":-1}
				""",
				"""
				{"productName":"   "}
				""",
				"""
				{"productName":"A"}
				""",
				"""
				{"description":" 1234 "}
				""",
				"""
				{"categoryTags":["   "]}
				""",
				"""
				{"categoryTags":[null]}
				""");

		for (String body : invalidPatches) {
			mockMvc.perform(patch("/api/listings/{id}", productId)
						.contentType(MediaType.APPLICATION_JSON)
						.content(body))
					.andExpect(status().isBadRequest());
		}

		// Verify stored state was not mutated by any failed PATCH.
		mockMvc.perform(get("/api/listings/{id}", productId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.productName").value("Glazed tea mug"))
				.andExpect(jsonPath("$.description").value("Handmade blue stoneware mug"))
				.andExpect(jsonPath("$.categoryTags[0]").value("drinkware"))
				.andExpect(jsonPath("$.ownerId").value(sellerId));

		// Empty array clears tags.
		mockMvc.perform(patch("/api/listings/{id}", productId)
					.contentType(MediaType.APPLICATION_JSON)
					.content("""
							{"categoryTags":[]}
							"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.categoryTags").isEmpty());
	}

	private long createSellerAndReturnId(String jsonBody) throws Exception {
		MvcResult result = mockMvc.perform(post("/api/profiles")
					.contentType(MediaType.APPLICATION_JSON)
					.content(jsonBody))
				.andExpect(status().isCreated())
				.andReturn();
		return responseId(result);
	}

	private long createProductAndReturnId(String jsonBody) throws Exception {
		MvcResult result = mockMvc.perform(post("/api/listings")
					.contentType(MediaType.APPLICATION_JSON)
					.content(jsonBody))
				.andExpect(status().isCreated())
				.andReturn();
		return responseId(result);
	}

	private long responseId(MvcResult result) throws Exception {
		JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());
		return response.get("id").longValue();
	}

	private String sellerJson(String shopName, String contactEmail, String shopDescription, List<String> tags)
			throws Exception {
		return objectMapper.writeValueAsString(new SellerPayload(shopName, contactEmail, shopDescription, tags));
	}

	private String productJson(String productName, String description, List<String> tags, Long ownerId)
			throws Exception {
		return objectMapper.writeValueAsString(new ProductPayload(productName, description, tags, ownerId));
	}

	private String buildEmailOfLength(int totalLength) {
		String local = "user";
		String tld = ".com";
		int remaining = totalLength - local.length() - 1 - tld.length();
		StringBuilder domain = new StringBuilder();
		while (remaining > 60) {
			domain.append("a".repeat(50)).append('.');
			remaining -= 51;
		}
		domain.append("a".repeat(remaining));
		String email = local + "@" + domain + tld;
		if (email.length() != totalLength) {
			throw new IllegalStateException("Expected email length " + totalLength + " but got " + email.length());
		}
		return email;
	}

	private record SellerPayload(String shopName, String contactEmail, String shopDescription,
			List<String> makerCategoryTags) {
	}

	private record ProductPayload(String productName, String description, List<String> categoryTags, Long ownerId) {
	}
}
