package com.example.nestmarket.seller.orders;

import com.example.nestmarket.data.models.Listing;
import com.example.nestmarket.data.models.Order;
import com.example.nestmarket.data.models.SellerOrder;
import com.example.nestmarket.data.models.UserProfile;
import com.example.nestmarket.data.repositories.ListingRepository;
import com.example.nestmarket.data.repositories.OrderRepository;
import com.example.nestmarket.data.repositories.UserRepository;
import com.example.nestmarket.utils.ProfileInitials;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Loads seller orders and fills in buyer names and listing photos.
 */
public final class SellerOrderLoader {

    public interface ListCallback {
        void onResult(List<SellerOrder> orders);

        void onError(Exception error);
    }

    public interface OrderCallback {
        void onResult(SellerOrder order);

        void onError(Exception error);
    }

    private final OrderRepository orders = new OrderRepository();
    private final ListingRepository listings = new ListingRepository();
    private final UserRepository users = new UserRepository();

    public void loadSellerOrders(boolean pendingOnly, ListCallback callback) {
        orders.getSellerOrders(new OrderRepository.OrdersCallback() {
            @Override
            public void onResult(List<Order> result) {
                List<Order> visible = pendingOnly
                        ? SellerOrderMapper.pendingOnly(result)
                        : result;
                enrichAll(visible, callback);
            }

            @Override
            public void onError(Exception error) {
                callback.onError(error);
            }
        });
    }

    public void loadOrder(String orderId, OrderCallback callback) {
        orders.getOrder(orderId, new OrderRepository.OrderCallback() {
            @Override
            public void onResult(Order order) {
                enrich(order, new EnrichCallback() {
                    @Override
                    public void onResult(SellerOrder sellerOrder) {
                        callback.onResult(sellerOrder);
                    }
                });
            }

            @Override
            public void onError(Exception error) {
                callback.onError(error);
            }
        });
    }

    private void enrichAll(List<Order> source, ListCallback callback) {
        if (source == null || source.isEmpty()) {
            callback.onResult(new ArrayList<>());
            return;
        }
        List<SellerOrder> enriched = new ArrayList<>();
        for (int i = 0; i < source.size(); i++) {
            enriched.add(null);
        }
        AtomicInteger remaining = new AtomicInteger(source.size());
        for (int i = 0; i < source.size(); i++) {
            final int index = i;
            enrich(source.get(i), sellerOrder -> {
                enriched.set(index, sellerOrder);
                if (remaining.decrementAndGet() == 0) {
                    List<SellerOrder> ready = new ArrayList<>();
                    for (SellerOrder order : enriched) {
                        if (order != null) {
                            ready.add(order);
                        }
                    }
                    callback.onResult(ready);
                }
            });
        }
    }

    private void enrich(Order order, EnrichCallback callback) {
        final String[] buyerName = {""};
        final String[] buyerPhone = {""};
        final String[] buyerEmail = {""};
        final String[] imageUrl = {""};
        AtomicInteger remaining = new AtomicInteger(2);

        Runnable finish = () -> {
            if (remaining.decrementAndGet() != 0) {
                return;
            }
            String name = buyerName[0].isEmpty() ? "Buyer" : buyerName[0];
            callback.onResult(new SellerOrder(
                    order.id,
                    order.listingId,
                    order.buyerId,
                    SellerOrderMapper.orderNumber(order.id),
                    order.status,
                    SellerOrderMapper.receivedLabel(order.createdAtMillis),
                    SellerOrderMapper.placedLabel(order.createdAtMillis),
                    order.listingTitle,
                    SellerOrderMapper.displayPrice(order.price),
                    name,
                    ProfileInitials.fromName(name),
                    buyerContactLine(buyerPhone[0], buyerEmail[0]),
                    order.pickupArea,
                    SellerOrderMapper.pickupNote(order.status),
                    imageUrl[0],
                    buyerPhone[0],
                    buyerEmail[0]
            ));
        };

        if (order.buyerId == null || order.buyerId.isEmpty()) {
            finish.run();
        } else {
            users.load(order.buyerId, new UserRepository.ProfileCallback() {
                @Override
                public void onResult(UserProfile profile) {
                    buyerName[0] = profile.fullName;
                    buyerPhone[0] = profile.phone;
                    buyerEmail[0] = profile.email;
                    finish.run();
                }

                @Override
                public void onError(Exception error) {
                    finish.run();
                }
            });
        }

        if (order.listingId == null || order.listingId.isEmpty()) {
            finish.run();
        } else {
            listings.get(order.listingId, new ListingRepository.ListingCallback() {
                @Override
                public void onResult(Listing listing) {
                    imageUrl[0] = listing.firstImageUrl();
                    finish.run();
                }

                @Override
                public void onError(Exception error) {
                    finish.run();
                }
            });
        }
    }

    private static String buyerContactLine(String phone, String email) {
        if (phone != null && !phone.trim().isEmpty()) {
            return phone.trim();
        }
        if (email != null && !email.trim().isEmpty()) {
            return email.trim();
        }
        return "NestMarket buyer";
    }

    private interface EnrichCallback {
        void onResult(SellerOrder order);
    }
}
