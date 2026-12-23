package edu.sst.independentmakersmarketplace.dto;

import edu.sst.independentmakersmarketplace.validation.TrimmedSize;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record SellerProfileReplaceRequest(
		@NotBlank @TrimmedSize(min = 2, max = 100) String shopName,
		@NotBlank @Email @Size(max = 254) String contactEmail,
		@NotBlank @TrimmedSize(min = 5, max = 1_000) String shopDescription,
		@NotNull @Size(max = 10) List<@NotNull @TrimmedSize(min = 1, max = 40) String> makerCategoryTags) {
}
