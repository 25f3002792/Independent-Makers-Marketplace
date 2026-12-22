package edu.sst.independentmakersmarketplace.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.Set;

public record SellerProfileReplaceRequest(
		@NotBlank @Size(max = 255) String shopName,
		@NotBlank @Email @Size(max = 255) String contactEmail,
		@NotBlank @Size(max = 2_000) String shopDescription,
		@NotNull Set<@NotBlank @Size(max = 100) String> makerCategoryTags) {
}
