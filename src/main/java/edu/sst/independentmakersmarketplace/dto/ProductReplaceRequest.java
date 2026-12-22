package edu.sst.independentmakersmarketplace.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.Set;

public record ProductReplaceRequest(
		@NotBlank @Size(max = 255) String productName,
		@NotBlank @Size(max = 2_000) String description,
		@NotNull Set<@NotBlank @Size(max = 100) String> categoryTags,
		@NotNull @Positive Long ownerId) {
}
