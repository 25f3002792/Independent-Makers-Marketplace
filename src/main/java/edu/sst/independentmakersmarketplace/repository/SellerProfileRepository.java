package edu.sst.independentmakersmarketplace.repository;

import edu.sst.independentmakersmarketplace.entity.SellerProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface SellerProfileRepository extends JpaRepository<SellerProfile, Long> {

	@Query("select sellerProfile from SellerProfile sellerProfile "
			+ "where lower(sellerProfile.contactEmail) = lower(:email)")
	Optional<SellerProfile> findByEmailIgnoreCase(@Param("email") String email);

	@Query("select distinct sellerProfile from SellerProfile sellerProfile "
			+ "join sellerProfile.makerCategoryTags tag "
			+ "where lower(tag) = lower(:tag)")
	List<SellerProfile> findDistinctByTag(@Param("tag") String tag);
}
