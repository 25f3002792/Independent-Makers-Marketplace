package edu.sst.independentmakersmarketplace;

import edu.sst.independentmakersmarketplace.dto.ProductCreateRequest;
import edu.sst.independentmakersmarketplace.dto.ProductPatchRequest;
import edu.sst.independentmakersmarketplace.dto.ProductReplaceRequest;
import edu.sst.independentmakersmarketplace.dto.ProductResponse;
import edu.sst.independentmakersmarketplace.dto.SellerProfileCreateRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfilePatchRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfileReplaceRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfileResponse;
import edu.sst.independentmakersmarketplace.entity.SellerProfile;
import edu.sst.independentmakersmarketplace.exception.DuplicateSellerProfileEmailException;
import edu.sst.independentmakersmarketplace.exception.InvalidRequestException;
import edu.sst.independentmakersmarketplace.exception.ProductNotFoundException;
import edu.sst.independentmakersmarketplace.exception.SellerProfileNotFoundException;
import edu.sst.independentmakersmarketplace.repository.ProductRepository;
import edu.sst.independentmakersmarketplace.repository.SellerProfileRepository;
import edu.sst.independentmakersmarketplace.service.ProductService;
import edu.sst.independentmakersmarketplace.service.SellerProfileService;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class Lab03ServiceAndPersistenceTests {

	@Autowired
	private SellerProfileService sellerProfileService;

	@Autowired
	private ProductService productService;

	@Autowired
	private SellerProfileRepository sellerProfileRepository;

	@Autowired
	private ProductRepository productRepository;

	@BeforeEach
	void clearDatabase() {
		productRepository.deleteAll();
		sellerProfileRepository.deleteAll();
	}

	@Test
	void serviceThrowsSpecificCustomExceptionsForMissingResources() {
		long sellerId = createSeller("Clay Studio", "clay@example.test", "Makes ceramics", List.of("ceramics")).id();
		long productId = createProduct("Glazed mug", "Handmade mug", List.of("drinkware"), sellerId).id();

		assertThrows(SellerProfileNotFoundException.class, () -> sellerProfileService.findById(9_999L));
		assertThrows(SellerProfileNotFoundException.class, () -> sellerProfileService.replace(9_999L,
				new SellerProfileReplaceRequest("Shop", "s@example.test", "Valid desc", List.of())));
		assertThrows(SellerProfileNotFoundException.class, () -> sellerProfileService.patch(9_999L,
				new SellerProfilePatchRequest()));

		assertThrows(ProductNotFoundException.class, () -> productService.findById(9_999L));
		assertThrows(ProductNotFoundException.class, () -> productService.replace(9_999L,
				new ProductReplaceRequest("Mug", "Valid desc", List.of(), sellerId)));
		assertThrows(ProductNotFoundException.class, () -> productService.patch(9_999L,
				new ProductPatchRequest()));

		assertThrows(SellerProfileNotFoundException.class, () -> productService.create(
				new ProductCreateRequest("Orphan mug", "No owner here", List.of(), 9_999L)));
		assertThrows(SellerProfileNotFoundException.class, () -> productService.replace(productId,
				new ProductReplaceRequest("Updated mug", "Valid desc", List.of(), 9_999L)));
		ProductPatchRequest missingOwnerPatch = new ProductPatchRequest();
		missingOwnerPatch.setOwnerId(9_999L);
		assertThrows(SellerProfileNotFoundException.class, () -> productService.patch(productId, missingOwnerPatch));
		assertThrows(SellerProfileNotFoundException.class, () -> productService.findByOwnerId(9_999L, 0, 10));
	}

	@Test
	void directServiceGuardsThrowInvalidRequestExceptionForInvalidInputsBypassingProxy() {
		SellerProfileService rawSellerService = new SellerProfileService(sellerProfileRepository);
		ProductService rawProductService = new ProductService(productRepository, sellerProfileRepository);

		assertThrows(InvalidRequestException.class, () -> rawSellerService.findById(0L));
		assertThrows(InvalidRequestException.class, () -> rawSellerService.findById(-1L));
		assertThrows(InvalidRequestException.class, () -> rawSellerService.create(null));
		assertThrows(InvalidRequestException.class, () -> rawSellerService.searchByTag("   ", 0, 10));
		SellerProfilePatchRequest nullNamePatch = new SellerProfilePatchRequest();
		nullNamePatch.setShopName(null);
		long sellerId = createSeller("Clay Studio", "clay@example.test", "Makes ceramics", List.of()).id();
		assertThrows(InvalidRequestException.class, () -> rawSellerService.patch(sellerId, nullNamePatch));

		assertThrows(InvalidRequestException.class, () -> rawProductService.findById(0L));
		assertThrows(InvalidRequestException.class, () -> rawProductService.create(null));
		assertThrows(InvalidRequestException.class, () -> rawProductService.searchByTag(" ", 0, 10));
		assertThrows(InvalidRequestException.class, () -> rawProductService.findByOwnerId(-5L, 0, 10));
		ProductPatchRequest nullOwnerPatch = new ProductPatchRequest();
		nullOwnerPatch.setOwnerId(null);
		long productId = createProduct("Tea mug", "Stoneware mug", List.of(), sellerId).id();
		assertThrows(InvalidRequestException.class, () -> rawProductService.patch(productId, nullOwnerPatch));
	}

	@Test
	void emailUniquenessEnforcesCaseInsensitiveConflictsAndAllowsRetainingOrRecasingOwnEmail() {
		SellerProfileResponse first = createSeller("Clay Studio", "Clay@Example.test", "Makes ceramics", List.of("ceramics"));
		SellerProfileResponse second = createSeller("Wood Studio", "wood@example.test", "Makes woodware", List.of("wood"));

		assertEquals("Clay@Example.test", first.contactEmail());

		assertThrows(DuplicateSellerProfileEmailException.class,
				() -> createSeller("Dup Exact", "Clay@Example.test", "Duplicate exact", List.of()));
		assertThrows(DuplicateSellerProfileEmailException.class,
				() -> createSeller("Dup Case", "CLAY@EXAMPLE.TEST", "Duplicate case", List.of()));

		// Retaining own email and changing only capitalization both succeed on PUT and PATCH.
		SellerProfileResponse retained = sellerProfileService.replace(first.id(),
				new SellerProfileReplaceRequest("Clay Studio", "Clay@Example.test", "Makes ceramics", List.of("ceramics")));
		assertEquals("Clay@Example.test", retained.contactEmail());

		SellerProfileResponse recased = sellerProfileService.replace(first.id(),
				new SellerProfileReplaceRequest("Clay Studio", "CLAY@example.test", "Makes ceramics", List.of("ceramics")));
		assertEquals("CLAY@example.test", recased.contactEmail());

		SellerProfilePatchRequest recasePatch = new SellerProfilePatchRequest();
		recasePatch.setContactEmail("clay@EXAMPLE.test");
		SellerProfileResponse patchedRecase = sellerProfileService.patch(first.id(), recasePatch);
		assertEquals("clay@EXAMPLE.test", patchedRecase.contactEmail());

		// Updating to another seller's email fails with DuplicateSellerProfileEmailException.
		assertThrows(DuplicateSellerProfileEmailException.class, () -> sellerProfileService.replace(first.id(),
				new SellerProfileReplaceRequest("Should Fail", "WOOD@EXAMPLE.TEST", "Should not save", List.of("bad"))));
		SellerProfilePatchRequest conflictPatch = new SellerProfilePatchRequest();
		conflictPatch.setShopName("Should Not Persist");
		conflictPatch.setContactEmail("WOOD@example.test");
		assertThrows(DuplicateSellerProfileEmailException.class, () -> sellerProfileService.patch(first.id(), conflictPatch));

		// Verify first seller remains unchanged after failed replace and patch.
		SellerProfileResponse reloaded = sellerProfileService.findById(first.id());
		assertEquals("Clay Studio", reloaded.shopName());
		assertEquals("clay@EXAMPLE.test", reloaded.contactEmail());
		assertEquals("Makes ceramics", reloaded.shopDescription());
		assertEquals(Set.of("ceramics"), reloaded.makerCategoryTags());
		assertEquals("wood@example.test", sellerProfileService.findById(second.id()).contactEmail());
	}

	@Test
	void databaseRejectsCaseInsensitiveDuplicateEmailsEvenWhenServicePrecheckIsBypassed() {
		SellerProfile first = new SellerProfile();
		first.setShopName("Clay Studio");
		first.setContactEmail("Clay@Example.test");
		first.setShopDescription("Makes ceramic kitchenware");
		first.setMakerCategoryTags(Set.of("ceramics"));
		sellerProfileRepository.saveAndFlush(first);

		SellerProfile duplicate = new SellerProfile();
		duplicate.setShopName("Another Studio");
		duplicate.setContactEmail("clay@example.test");
		duplicate.setShopDescription("Should fail at DB constraint");
		duplicate.setMakerCategoryTags(Set.of("other"));

		DataIntegrityViolationException ex = assertThrows(DataIntegrityViolationException.class,
				() -> sellerProfileRepository.saveAndFlush(duplicate));
		assertTrue(hasConstraintName(ex, SellerProfile.NORMALIZED_EMAIL_CONSTRAINT),
				"Expected constraint " + SellerProfile.NORMALIZED_EMAIL_CONSTRAINT + " on exception: " + ex);
	}

	@Test
	void unrelatedDatabaseIntegrityViolationIsNotTranslatedToDuplicateEmailException() {
		SellerProfile missingShopName = new SellerProfile();
		missingShopName.setContactEmail("unique@example.test");
		missingShopName.setShopDescription("Valid description");
		missingShopName.setMakerCategoryTags(Set.of("clay"));

		// Bypassing service Bean Validation triggers a NOT NULL violation on shop_name.
		DataIntegrityViolationException ex = assertThrows(DataIntegrityViolationException.class,
				() -> sellerProfileRepository.saveAndFlush(missingShopName));
		assertTrue(!hasConstraintName(ex, SellerProfile.NORMALIZED_EMAIL_CONSTRAINT));
	}

	@Test
	void concurrentDuplicateEmailCreationAllowsExactlyOneSuccessAndOneDuplicateException() throws Exception {
		int threads = 2;
		CountDownLatch ready = new CountDownLatch(threads);
		CountDownLatch start = new CountDownLatch(1);
		AtomicInteger successes = new AtomicInteger();
		AtomicInteger duplicates = new AtomicInteger();

		ExecutorService executor = Executors.newFixedThreadPool(threads);
		try {
			List<Future<?>> futures = List.of(
					executor.submit(() -> attemptConcurrentCreate("Studio One", "race@example.test", ready, start, successes, duplicates)),
					executor.submit(() -> attemptConcurrentCreate("Studio Two", "RACE@EXAMPLE.TEST", ready, start, successes, duplicates)));
			ready.await();
			start.countDown();
			for (Future<?> future : futures) {
				future.get();
			}
		} finally {
			executor.shutdownNow();
		}

		assertEquals(1, successes.get(), "Exactly one concurrent create should succeed");
		assertEquals(1, duplicates.get(), "Exactly one concurrent create should fail with DuplicateSellerProfileEmailException");
		assertEquals(1, sellerProfileRepository.count());
	}

	@Test
	void failedProductOperationsLeaveStoredRecordsUnchanged() {
		long sellerId = createSeller("Clay Studio", "clay@example.test", "Makes ceramics", List.of("ceramics")).id();
		ProductResponse original = createProduct("Glazed tea mug", "Handmade blue mug", List.of("drinkware"), sellerId);

		assertThrows(SellerProfileNotFoundException.class, () -> productService.replace(original.id(),
				new ProductReplaceRequest("Changed name", "Changed desc", List.of("other"), 9_999L)));

		ProductPatchRequest badPatch = new ProductPatchRequest();
		badPatch.setProductName("Should not save");
		badPatch.setDescription("Should not save either");
		badPatch.setCategoryTags(List.of("wrong"));
		badPatch.setOwnerId(9_999L);
		assertThrows(SellerProfileNotFoundException.class, () -> productService.patch(original.id(), badPatch));

		ProductResponse reloaded = productService.findById(original.id());
		assertEquals("Glazed tea mug", reloaded.productName());
		assertEquals("Handmade blue mug", reloaded.description());
		assertEquals(Set.of("drinkware"), reloaded.categoryTags());
		assertEquals(sellerId, reloaded.ownerId());

		// Failed creation leaves no partial record.
		assertEquals(1, productRepository.count());
		assertThrows(SellerProfileNotFoundException.class, () -> productService.create(
				new ProductCreateRequest("Orphan", "No owner here", List.of("x"), 9_999L)));
		assertEquals(1, productRepository.count());
	}

	private void attemptConcurrentCreate(String shopName, String email, CountDownLatch ready,
			CountDownLatch start, AtomicInteger successes, AtomicInteger duplicates) {
		ready.countDown();
		try {
			start.await();
			sellerProfileService.create(new SellerProfileCreateRequest(shopName, email, "Concurrent test shop", List.of("clay")));
			successes.incrementAndGet();
		} catch (DuplicateSellerProfileEmailException ex) {
			duplicates.incrementAndGet();
		} catch (InterruptedException ex) {
			Thread.currentThread().interrupt();
			throw new RuntimeException(ex);
		}
	}

	private boolean hasConstraintName(Throwable throwable, String expected) {
		Throwable current = throwable;
		while (current != null) {
			if (current instanceof ConstraintViolationException cve && cve.getConstraintName() != null) {
				if (cve.getConstraintName().toLowerCase(Locale.ROOT).contains(expected)) {
					return true;
				}
			}
			current = current.getCause();
		}
		return false;
	}

	private SellerProfileResponse createSeller(String name, String email, String desc, List<String> tags) {
		return sellerProfileService.create(new SellerProfileCreateRequest(name, email, desc, tags));
	}

	private ProductResponse createProduct(String name, String desc, List<String> tags, long ownerId) {
		return productService.create(new ProductCreateRequest(name, desc, tags, ownerId));
	}
}
