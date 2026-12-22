package edu.sst.independentmakersmarketplace.dto;

import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.Set;

/**
 * A null field is treated as not supplied. An empty tag set intentionally clears all tags.
 */
public record ProductPatchRequest(
		@Size(min = 1, max = 255) String productName,
		@Size(min = 1, max = 2_000) String description,
		Set<@Size(min = 1, max = 100) String> categoryTags,
		@Positive Long ownerId) {
}
