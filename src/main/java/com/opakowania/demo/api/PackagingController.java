package com.opakowania.demo.api;

import com.opakowania.demo.domain.MaterialType;
import com.opakowania.demo.domain.Order;
import com.opakowania.demo.domain.OrderItem;
import com.opakowania.demo.domain.PackagingCalculator;
import com.opakowania.demo.domain.PackagingComponent;
import com.opakowania.demo.domain.PackagingValidator;
import com.opakowania.demo.repository.PackagingComponentEntity;
import com.opakowania.demo.repository.PackagingComponentRepository;
import com.opakowania.demo.repository.ProductPackagingEntity;
import com.opakowania.demo.repository.ProductPackagingRepository;
import com.opakowania.demo.service.PdfReportService;
import com.opakowania.demo.service.WooCommerceClientService;
import io.vavr.control.Either;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/packaging")
public class PackagingController {

    private final PackagingComponentRepository componentRepository;
    private final ProductPackagingRepository productPackagingRepository;
    private final PdfReportService pdfReportService;
    private final WooCommerceClientService wooCommerceClientService;

    public PackagingController(
            PackagingComponentRepository componentRepository,
            ProductPackagingRepository productPackagingRepository,
            PdfReportService pdfReportService,
            WooCommerceClientService wooCommerceClientService
    ) {
        this.componentRepository = componentRepository;
        this.productPackagingRepository = productPackagingRepository;
        this.pdfReportService = pdfReportService;
        this.wooCommerceClientService = wooCommerceClientService;
    }

    @GetMapping("/components")
    public Flux<PackagingComponentEntity> getAllComponents() {
        return componentRepository.findAll();
    }

    @GetMapping("/components/{id}")
    public Mono<ResponseEntity<PackagingComponentEntity>> getComponentById(@PathVariable Long id) {
        return componentRepository.findById(id)
                .map(ResponseEntity::ok)
                .defaultIfEmpty(ResponseEntity.notFound().build());
    }

    @PostMapping("/components")
    public Mono<ResponseEntity<?>> createComponent(@RequestBody CreateComponentRequest request) {
        var validation = PackagingValidator.validateComponent(
                request.name(),
                request.materialType(),
                request.weightInGrams()
        );

        if (validation.isInvalid()) {
            return Mono.just(
                    ResponseEntity.badRequest().body(Map.of("errors", validation.getError().toJavaList()))
            );
        }

        PackagingComponentEntity entity = new PackagingComponentEntity(
                null,
                request.name().trim(),
                request.materialType().toUpperCase().trim(),
                request.weightInGrams()
        );

        return componentRepository.save(entity)
                .map(saved -> ResponseEntity.status(HttpStatus.CREATED).body(saved));
    }

    @GetMapping("/products/{productIdentifier}/packaging")
    public Flux<ProductPackagingEntity> getProductPackaging(@PathVariable String productIdentifier) {
        return productPackagingRepository.findByProductIdentifier(productIdentifier.trim());
    }

    @PostMapping("/products/assign")
    public Mono<ResponseEntity<ProductPackagingEntity>> assignComponentToProduct(
            @RequestBody AssignComponentRequest request
    ) {
        ProductPackagingEntity entity = new ProductPackagingEntity(
                null,
                request.productIdentifier().trim(),
                request.componentId(),
                request.quantity() <= 0 ? 1 : request.quantity()
        );

        return productPackagingRepository.save(entity)
                .map(saved -> ResponseEntity.status(HttpStatus.CREATED).body(saved));
    }

    @PostMapping("/products/assign-batch")
    @Transactional
    public Flux<ProductPackagingEntity> assignComponentsBatch(@RequestBody AssignBatchRequest request) {
        String sku = request.productIdentifier().trim();
        return Flux.fromIterable(request.components())
                .map(c -> new ProductPackagingEntity(
                        null,
                        sku,
                        c.componentId(),
                        c.quantity() <= 0 ? 1 : c.quantity()
                ))
                .flatMap(productPackagingRepository::save);
    }

    @PostMapping("/calculate")
    public Mono<ResponseEntity<?>> calculate(@RequestBody CalculateOrderRequest request) {
        if (request.items() == null || request.items().isEmpty()) {
            return Mono.just(ResponseEntity.badRequest().body(Map.of("error", "Brak pozycji w zamówieniu.")));
        }

        return Flux.fromIterable(request.items())
                .flatMap(item -> componentRepository.findById(item.componentId())
                        .map(entity -> MaterialType.fromString(entity.materialType())
                                .flatMap(mat -> PackagingComponent.create(entity.name(), mat, entity.weightInGrams()))
                                .flatMap(comp -> OrderItem.create("PROD-" + entity.id(), item.quantity(), List.of(comp)))
                        )
                        .defaultIfEmpty(Either.left("Nie znaleziono komponentu o ID: " + item.componentId()))
                )
                .collectList()
                .map(results -> {
                    var firstError = results.stream().filter(Either::isLeft).findFirst();
                    if (firstError.isPresent()) {
                        return ResponseEntity.badRequest().body(Map.of("error", firstError.get().getLeft()));
                    }
                    List<OrderItem> orderItems = results.stream().map(Either::get).toList();
                    return Order.create(UUID.randomUUID().toString(), Instant.now(), orderItems)
                            .fold(
                                    err -> ResponseEntity.badRequest().body(Map.of("error", err)),
                                    this::buildCalculationResponse
                            );
                });
    }

    @PostMapping("/calculate-by-products")
    public Mono<ResponseEntity<?>> calculateByProducts(@RequestBody CalculateProductsRequest request) {
        if (request.items() == null || request.items().isEmpty()) {
            return Mono.just(ResponseEntity.badRequest().body(Map.of("error", "Brak produktów w zamówieniu.")));
        }

        return createOrderFromProducts(request.items())
                .map(orderEither -> orderEither.fold(
                        err -> ResponseEntity.badRequest().body(Map.of("error", err)),
                        this::buildCalculationResponse
                ));
    }

    @PostMapping("/report/pdf")
    public Mono<ResponseEntity<byte[]>> generatePdfReport(
            @RequestBody CalculateProductsRequest request,
            @RequestParam(defaultValue = "de") String lang
    ) {
        if (request.items() == null || request.items().isEmpty()) {
            return Mono.just(ResponseEntity.badRequest().build());
        }

        return createOrderFromProducts(request.items())
                .map(orderEither -> orderEither.fold(
                        err -> ResponseEntity.badRequest().build(),
                        order -> {
                            Map<MaterialType, Double> weightByMaterial = PackagingCalculator.calculateOrderPackaging(order);

                            Map<String, Double> formattedWeights = weightByMaterial.entrySet().stream()
                                    .collect(Collectors.toMap(
                                            e -> e.getKey().getClass().getSimpleName(),
                                            Map.Entry::getValue
                                    ));

                            double totalWeight = formattedWeights.values().stream()
                                    .mapToDouble(Double::doubleValue)
                                    .sum();

                            byte[] pdfBytes = pdfReportService.generatePackagingReport(
                                    order.orderId(),
                                    request.items(),
                                    formattedWeights,
                                    totalWeight,
                                    lang
                            );

                            return ResponseEntity.ok()
                                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=raport-opakowan-" + order.orderId() + ".pdf")
                                    .contentType(MediaType.APPLICATION_PDF)
                                    .body(pdfBytes);
                        }
                ));
    }

    @GetMapping("/report/woocommerce-pdf")
    public Mono<ResponseEntity<byte[]>> generateWooCommerceReport(
            @RequestParam(required = false) String after,
            @RequestParam(required = false) String before,
            @RequestParam(defaultValue = "de") String lang
    ) {
        return wooCommerceClientService.fetchCompletedOrders(after, before)
                .flatMap(wcOrder -> {
                    List<CalculateProductsRequest.ProductItem> singleOrderItems = (wcOrder.lineItems() == null ? List.<WooCommerceOrder.LineItem>of() : wcOrder.lineItems())
                            .stream()
                            .filter(li -> li.sku() != null && !li.sku().isBlank() && li.quantity() > 0)
                            .map(li -> new CalculateProductsRequest.ProductItem(li.sku().trim(), li.quantity()))
                            .toList();
                    if (singleOrderItems.isEmpty()) {
                        return Mono.empty();
                    }
                    return createOrderFromProducts(singleOrderItems)
                            .map(either -> Map.entry(singleOrderItems, either));
                })
                .collectList()
                .map(results -> {
                    if (results.isEmpty()) {
                        return ResponseEntity.noContent().build();
                    }
                    var firstError = results.stream().filter(e -> e.getValue().isLeft()).findFirst();
                    if (firstError.isPresent()) {
                        return ResponseEntity.badRequest().build();
                    }

                    List<Order> domainOrders = results.stream().map(e -> e.getValue().get()).toList();
                    Map<MaterialType, Double> weightByMaterial = PackagingCalculator.aggregateOrdersPackaging(domainOrders);

                    Map<String, Double> formattedWeights = weightByMaterial.entrySet().stream()
                            .collect(Collectors.toMap(
                                    e -> e.getKey().getClass().getSimpleName(),
                                    Map.Entry::getValue
                            ));

                    double totalWeight = formattedWeights.values().stream()
                            .mapToDouble(Double::doubleValue)
                            .sum();

                    Map<String, Integer> aggregatedQuantities = results.stream()
                            .flatMap(e -> e.getKey().stream())
                            .collect(Collectors.groupingBy(
                                    CalculateProductsRequest.ProductItem::productIdentifier,
                                    Collectors.summingInt(CalculateProductsRequest.ProductItem::quantity)
                            ));

                    List<CalculateProductsRequest.ProductItem> consolidatedItems = aggregatedQuantities.entrySet().stream()
                            .map(e -> new CalculateProductsRequest.ProductItem(e.getKey(), e.getValue()))
                            .toList();

                    byte[] pdfBytes = pdfReportService.generatePackagingReport(
                            "WC-REPORT",
                            consolidatedItems,
                            formattedWeights,
                            totalWeight,
                            lang
                    );

                    return ResponseEntity.ok()
                            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=raport-woocommerce.pdf")
                            .contentType(MediaType.APPLICATION_PDF)
                            .body(pdfBytes);
                });
    }

    private Mono<Either<String, Order>> createOrderFromProducts(List<CalculateProductsRequest.ProductItem> items) {
        return Flux.fromIterable(items)
                .flatMap(productItem -> productPackagingRepository.findByProductIdentifier(productItem.productIdentifier())
                        .flatMap(mapping -> componentRepository.findById(mapping.componentId())
                                .map(compEntity -> MaterialType.fromString(compEntity.materialType())
                                        .flatMap(mat -> PackagingComponent.create(
                                                compEntity.name(),
                                                mat,
                                                compEntity.weightInGrams() * mapping.quantity()
                                        ))
                                )
                                .defaultIfEmpty(Either.left("Nie znaleziono komponentu o ID: " + mapping.componentId()))
                        )
                        .collectList()
                        .map(componentResults -> {
                            var firstError = componentResults.stream().filter(Either::isLeft).findFirst();
                            if (firstError.isPresent()) {
                                return Either.<String, OrderItem>left(firstError.get().getLeft());
                            }
                            List<PackagingComponent> components = componentResults.stream().map(Either::get).toList();
                            return OrderItem.create(productItem.productIdentifier(), productItem.quantity(), components);
                        })
                )
                .collectList()
                .map(itemResults -> {
                    var firstError = itemResults.stream().filter(Either::isLeft).findFirst();
                    if (firstError.isPresent()) {
                        return Either.left(firstError.get().getLeft());
                    }
                    List<OrderItem> orderItems = new ArrayList<>(itemResults.stream().map(Either::get).toList());
                    List<PackagingComponent> shippingBoxes = PackagingCalculator.selectShippingBoxes(orderItems);
                    if (!shippingBoxes.isEmpty()) {
                        OrderItem.create("SHIPPING-BOX", 1, shippingBoxes).peek(orderItems::add);
                    }
                    return Order.create(UUID.randomUUID().toString(), Instant.now(), orderItems);
                });
    }

    private ResponseEntity<?> buildCalculationResponse(Order order) {
        Map<MaterialType, Double> weightByMaterial = PackagingCalculator.calculateOrderPackaging(order);

        Map<String, Double> formattedWeights = weightByMaterial.entrySet().stream()
                .collect(Collectors.toMap(
                        e -> e.getKey().getClass().getSimpleName(),
                        Map.Entry::getValue
                ));

        double totalWeight = formattedWeights.values().stream()
                .mapToDouble(Double::doubleValue)
                .sum();

        return ResponseEntity.ok(Map.of(
                "orderId", order.orderId(),
                "totalWeightInGrams", totalWeight,
                "weightsByMaterial", formattedWeights
        ));
    }
}
