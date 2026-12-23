package edu.sst.independentmakersmarketplace.repository;

import edu.sst.independentmakersmarketplace.entity.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductRepository extends JpaRepository<Product, Long> {

	@Query(value = "select distinct product from Product product "
			+ "join product.categoryTags tag "
			+ "where lower(tag) = lower(:tag)",
			countQuery = "select count(distinct product) from Product product "
			+ "join product.categoryTags tag "
			+ "where lower(tag) = lower(:tag)")
	Page<Product> findDistinctByTag(@Param("tag") String tag, Pageable pageable);

	@Query(value = "select product from Product product where product.sellerProfile.id = :ownerId",
			countQuery = "select count(product) from Product product where product.sellerProfile.id = :ownerId")
	Page<Product> findByOwner_Id(@Param("ownerId") Long ownerId, Pageable pageable);
}
