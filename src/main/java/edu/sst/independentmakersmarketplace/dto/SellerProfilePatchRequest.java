package edu.sst.independentmakersmarketplace.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import edu.sst.independentmakersmarketplace.validation.TrimmedSize;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Tracks whether each field was supplied in the JSON payload so that omitted fields remain
 * unchanged while explicit JSON {@code null} values are rejected by validation.
 */
public class SellerProfilePatchRequest {

	@JsonIgnore
	private boolean shopNamePresent;

	@TrimmedSize(min = 2, max = 100)
	private String shopName;

	@JsonIgnore
	private boolean contactEmailPresent;

	@TrimmedSize(min = 1, max = 254)
	@Email
	@Size(max = 254)
	private String contactEmail;

	@JsonIgnore
	private boolean shopDescriptionPresent;

	@TrimmedSize(min = 5, max = 1_000)
	private String shopDescription;

	@JsonIgnore
	private boolean makerCategoryTagsPresent;

	@Size(max = 10)
	private List<@NotNull @TrimmedSize(min = 1, max = 40) String> makerCategoryTags;

	public SellerProfilePatchRequest() {
	}

	public boolean hasShopName() {
		return shopNamePresent;
	}

	public String getShopName() {
		return shopName;
	}

	public void setShopName(String shopName) {
		this.shopNamePresent = true;
		this.shopName = shopName;
	}

	public boolean hasContactEmail() {
		return contactEmailPresent;
	}

	public String getContactEmail() {
		return contactEmail;
	}

	public void setContactEmail(String contactEmail) {
		this.contactEmailPresent = true;
		this.contactEmail = contactEmail;
	}

	public boolean hasShopDescription() {
		return shopDescriptionPresent;
	}

	public String getShopDescription() {
		return shopDescription;
	}

	public void setShopDescription(String shopDescription) {
		this.shopDescriptionPresent = true;
		this.shopDescription = shopDescription;
	}

	public boolean hasMakerCategoryTags() {
		return makerCategoryTagsPresent;
	}

	public List<String> getMakerCategoryTags() {
		return makerCategoryTags;
	}

	public void setMakerCategoryTags(List<String> makerCategoryTags) {
		this.makerCategoryTagsPresent = true;
		this.makerCategoryTags = makerCategoryTags;
	}

	@JsonIgnore
	@AssertTrue(message = "shopName must not be null")
	public boolean isShopNameNotNullWhenPresent() {
		return !shopNamePresent || shopName != null;
	}

	@JsonIgnore
	@AssertTrue(message = "contactEmail must not be null")
	public boolean isContactEmailNotNullWhenPresent() {
		return !contactEmailPresent || contactEmail != null;
	}

	@JsonIgnore
	@AssertTrue(message = "shopDescription must not be null")
	public boolean isShopDescriptionNotNullWhenPresent() {
		return !shopDescriptionPresent || shopDescription != null;
	}

	@JsonIgnore
	@AssertTrue(message = "makerCategoryTags must not be null")
	public boolean isMakerCategoryTagsNotNullWhenPresent() {
		return !makerCategoryTagsPresent || makerCategoryTags != null;
	}
}
