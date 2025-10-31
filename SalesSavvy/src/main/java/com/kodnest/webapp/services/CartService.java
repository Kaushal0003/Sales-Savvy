package com.kodnest.webapp.services;

import java.util.*;


import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.kodnest.webapp.entities.CartItem;
import com.kodnest.webapp.entities.Product;
import com.kodnest.webapp.entities.ProductImage;
import com.kodnest.webapp.entities.User;
import com.kodnest.webapp.repositories.CartRepository;
import com.kodnest.webapp.repositories.ProductImageRepository;
import com.kodnest.webapp.repositories.ProductRepository;
import com.kodnest.webapp.repositories.UserRepository;

@Service
public class CartService {

	@Autowired
	private CartRepository cartRepository;
	
	@Autowired
	private UserRepository userRepository;
	
	@Autowired
	private ProductRepository productRepository;
	
	@Autowired
	private ProductImageRepository productImageRepository;
	
	
	// Add an item to the cart
	public void addToCart(int userId, int productId, int quantity) {
		User user = userRepository.findById(userId).orElseThrow(() -> new RuntimeException("User id not found"));
		
		Product product = productRepository.findById(productId).orElseThrow(() -> new RuntimeException("product not found"));
		
		// Fetch cart item for this userId and productId
		Optional<CartItem> existingItem = cartRepository.findByUserAndProduct(userId, productId);
		
		if(existingItem.isPresent()) {
			CartItem cartItem = existingItem.get();
			cartItem.setQuantity(cartItem.getQuantity()+quantity);
			cartRepository.save(cartItem);
		} else {
			CartItem newItem  = new CartItem(user, product, quantity);
			cartRepository.save(newItem);
		}
	}
	
	// Get the total cart item count for a user
	public int getCartItemCount(int userId) {
		return cartRepository.countTotalItems(userId);
	}
	
	
	// Get Cart Items for a User
	public Map<String, Object> getCartItems(int userId) {
		// Fetch the cart items for the user with product details
		List<CartItem> cartItems = cartRepository.findCartItemsWithProductDetails(userId);
		
		// Create a response map to hold the cart details
		Map<String, Object> response = new HashMap<>();
		User user = userRepository.findById(userId).orElseThrow(() -> new IllegalArgumentException("User not found"));
		
		response.put("username", user.getUsername());
		response.put("role", user.getRole().name());
		
		// List to hold the product details
		List<Map<String, Object>> products = new ArrayList<>();
		
		int overallTotalPrice = 0;
		
		for(CartItem cartItem : cartItems ) {
			Map<String, Object> productDetails = new HashMap<>();
			
			// Get product details
			Product product = cartItem.getProduct();
			
			// Fetch product images from the ProductImageRepository
			List<ProductImage> productImages = productImageRepository.findByProduct_ProductId(product.getProductId());
			
			String imageUrl = (productImages != null && !productImages.isEmpty()) ? productImages.get(0).getImageUrl() : "default-image-url";
			
			// Populate product details into the map
			productDetails.put("product_id", product.getProductId());
			productDetails.put("image_url", imageUrl);
			productDetails.put("name", product.getName());
			productDetails.put("description", product.getDescription());
			productDetails.put("price_per_unit", product.getPrice());
			productDetails.put("quantity", cartItem.getQuantity());
			productDetails.put("total_price", cartItem.getQuantity() * product.getPrice().doubleValue());
			
			// Add the product details to the products list
			products.add(productDetails);
			
			// Add to the overall total price
			overallTotalPrice += cartItem.getQuantity() * product.getPrice().doubleValue();
			
		}
		
		// Prepare the final cart response
		Map<String, Object> cart = new HashMap<>();
		cart.put("products", products);
		cart.put("overall_total_price", overallTotalPrice );
		
		// Add the cart details to the response
		response.put("cart", cart);
		
		return response;
	}
	
	
	
	// Update Cart Item Quantity
	public void updateCartItemQuantity(int userId, int productId, int quantity) {
		User user = userRepository.findById(userId)
				.orElseThrow(() -> new IllegalArgumentException("User not found"));

		Product product = productRepository.findById(productId)
				.orElseThrow(() -> new IllegalArgumentException("Product not found"));

		
		// Fetch cart item for this userId and productId
		Optional<CartItem> existitgItem=cartRepository.findByUserAndProduct(userId, productId);
		
		if(existitgItem.isPresent()) {
			if(quantity == 0) {
				deleteCartItem(userId, productId);
			} else {
				CartItem cartItem =existitgItem.get();
				cartItem.setQuantity(quantity);
				cartRepository.save(cartItem);
			}
		}
	}
	
	// Delete Cart Item
	public void deleteCartItem(int userId, int productId) {
		User user = userRepository.findById(userId)
				.orElseThrow(() -> new IllegalArgumentException("User not found"));

		Product product = productRepository.findById(productId)
				.orElseThrow(() -> new IllegalArgumentException("Product not found"));
		cartRepository.deleteCartItem(userId, productId);
	}
}
