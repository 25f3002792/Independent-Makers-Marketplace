package edu.sst.independentmakersmarketplace.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;

@Entity
@Table(name = "seller_profiles", uniqueConstraints = @UniqueConstraint(
		name = SellerProfile.NORMALIZED_EMAIL_CONSTRAINT,
		columnNames = "normalized_email"))
public class SellerProfile {

	public static final String NORMALIZED_EMAIL_CONSTRAINT = "uk_seller_profiles_normalized_email";

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "shop_name", nullable = false)
	private String shopName;

	@Column(name = "contact_email", nullable = false, length = 254)
	private String contactEmail;

	@Column(name = "normalized_email", nullable = false, length = 254)
	private String normalizedEmail;

	@Column(name = "shop_description", nullable = false, length = 2_000)
	private String shopDescription;

	@ElementCollection
	@CollectionTable(name = "seller_profile_tags", joinColumns = @JoinColumn(name = "seller_profile_id"))
	@Column(name = "tag", nullable = false)
	private Set<String> makerCategoryTags = new LinkedHashSet<>();

	@JsonIgnore
	@OneToMany(mappedBy = "sellerProfile", fetch = FetchType.LAZY)
	private Set<Product> products = new LinkedHashSet<>();

	public SellerProfile() {
	}

	public Long getId() {
		return id;
	}

	public String getShopName() {
		return shopName;
	}

	public void setShopName(String shopName) {
		this.shopName = shopName;
	}

	public String getContactEmail() {
		return contactEmail;
	}

	public void setContactEmail(String contactEmail) {
		this.contactEmail = contactEmail;
		this.normalizedEmail = normalizeEmail(contactEmail);
	}

	public String getNormalizedEmail() {
		return normalizedEmail;
	}

	@PrePersist
	@PreUpdate
	void syncNormalizedEmail() {
		this.normalizedEmail = normalizeEmail(this.contactEmail);
	}

	public static String normalizeEmail(String email) {
		return email == null ? null : email.strip().toLowerCase(Locale.ROOT);
	}

	public String getShopDescription() {
		return shopDescription;
	}

	public void setShopDescription(String shopDescription) {
		this.shopDescription = shopDescription;
	}

	public Set<String> getMakerCategoryTags() {
		return makerCategoryTags;
	}

	public void setMakerCategoryTags(Set<String> makerCategoryTags) {
		this.makerCategoryTags = makerCategoryTags == null ? new LinkedHashSet<>() : new LinkedHashSet<>(makerCategoryTags);
	}

	public Set<Product> getProducts() {
		return products;
	}
}
