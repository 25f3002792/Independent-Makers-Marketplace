package edu.sst.independentmakersmarketplace.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import edu.sst.independentmakersmarketplace.validation.TrimmedSize;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Tracks whether each field was supplied in the JSON payload so that omitted fields remain
 * unchanged while explicit JSON {@code null} values are rejected by validation.
 */
public class ProductPatchRequest {

	@JsonIgnore
	private boolean productNamePresent;

	@TrimmedSize(min = 2, max = 100)
	private String productName;

	@JsonIgnore
	private boolean descriptionPresent;

	@TrimmedSize(min = 5, max = 1_000)
	private String description;

	@JsonIgnore
	private boolean categoryTagsPresent;

	@Size(max = 10)
	private List<@NotNull @TrimmedSize(min = 1, max = 40) String> categoryTags;

	@JsonIgnore
	private boolean ownerIdPresent;

	@Positive
	private Long ownerId;

	public ProductPatchRequest() {
	}

	public boolean hasProductName() {
		return productNamePresent;
	}

	public String getProductName() {
		return productName;
	}

	public void setProductName(String productName) {
		this.productNamePresent = true;
		this.productName = productName;
	}

	public boolean hasDescription() {
		return descriptionPresent;
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.descriptionPresent = true;
		this.description = description;
	}

	public boolean hasCategoryTags() {
		return categoryTagsPresent;
	}

	public List<String> getCategoryTags() {
		return categoryTags;
	}

	public void setCategoryTags(List<String> categoryTags) {
		this.categoryTagsPresent = true;
		this.categoryTags = categoryTags;
	}

	public boolean hasOwnerId() {
		return ownerIdPresent;
	}

	public Long getOwnerId() {
		return ownerId;
	}

	public void setOwnerId(Long ownerId) {
		this.ownerIdPresent = true;
		this.ownerId = ownerId;
	}

	@JsonIgnore
	@AssertTrue(message = "productName must not be null")
	public boolean isProductNameNotNullWhenPresent() {
		return !productNamePresent || productName != null;
	}

	@JsonIgnore
	@AssertTrue(message = "description must not be null")
	public boolean isDescriptionNotNullWhenPresent() {
		return !descriptionPresent || description != null;
	}

	@JsonIgnore
	@AssertTrue(message = "categoryTags must not be null")
	public boolean isCategoryTagsNotNullWhenPresent() {
		return !categoryTagsPresent || categoryTags != null;
	}

	@JsonIgnore
	@AssertTrue(message = "ownerId must not be null")
	public boolean isOwnerIdNotNullWhenPresent() {
		return !ownerIdPresent || ownerId != null;
	}
}
