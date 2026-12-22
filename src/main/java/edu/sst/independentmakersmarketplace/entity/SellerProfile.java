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
import jakarta.persistence.Table;

import java.util.LinkedHashSet;
import java.util.Set;

@Entity
@Table(name = "seller_profiles")
public class SellerProfile {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "shop_name", nullable = false)
	private String shopName;

	@Column(name = "contact_email", nullable = false, unique = true)
	private String contactEmail;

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
