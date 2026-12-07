CREATE TABLE IF NOT EXISTS PACKAGING_COMPONENTS (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    material_type VARCHAR(50) NOT NULL,
    weight_in_grams DOUBLE NOT NULL
);

CREATE TABLE IF NOT EXISTS PRODUCT_PACKAGING (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    product_identifier VARCHAR(255) NOT NULL,
    component_id BIGINT NOT NULL,
    quantity INT NOT NULL
);

INSERT INTO PACKAGING_COMPONENTS (name, material_type, weight_in_grams)
SELECT * FROM (
    SELECT 'Doypack 200g', 'PLASTIK', 14.50 UNION ALL
    SELECT 'Folia chocostick / lizak', 'PLASTIK', 2.50 UNION ALL
    SELECT 'Folia tabliczka czekolady 100g', 'PLASTIK', 4.00 UNION ALL
    SELECT 'Folia bąbelkowa (szkło / porcelana)', 'PLASTIK', 8.00 UNION ALL
    SELECT 'Słoik szklany 200ml', 'SZKLO', 145.00 UNION ALL
    SELECT 'SizzlePak', 'PAPIER', 25.00 UNION ALL
    SELECT 'Karton wysyłkowy mały', 'PAPIER', 85.00 UNION ALL
    SELECT 'Karton wysyłkowy duży', 'PAPIER', 195.00 UNION ALL
    SELECT 'Taśma papierowa', 'PAPIER', 4.00
) AS tmp
WHERE NOT EXISTS (SELECT 1 FROM PACKAGING_COMPONENTS);

INSERT INTO PRODUCT_PACKAGING (product_identifier, component_id, quantity)
SELECT sku, comp_id, qty FROM (
    -- Kawy 200g (8 SKU): Doypack + karton wysyłkowy mały (7) + taśma papierowa (9)
    SELECT 'ZK-YB-200' AS sku, 1 AS comp_id, 1 AS qty UNION ALL
    SELECT 'ZK-YB-200', 7, 1 UNION ALL
    SELECT 'ZK-YB-200', 9, 1 UNION ALL
    SELECT 'ZK-SE-200', 1, 1 UNION ALL
    SELECT 'ZK-SE-200', 7, 1 UNION ALL
    SELECT 'ZK-SE-200', 9, 1 UNION ALL
    SELECT 'ZK-NIC-200', 1, 1 UNION ALL
    SELECT 'ZK-NIC-200', 7, 1 UNION ALL
    SELECT 'ZK-NIC-200', 9, 1 UNION ALL
    SELECT 'ZK-COL-200', 1, 1 UNION ALL
    SELECT 'ZK-COL-200', 7, 1 UNION ALL
    SELECT 'ZK-COL-200', 9, 1 UNION ALL
    SELECT 'ZK-DEC-200', 1, 1 UNION ALL
    SELECT 'ZK-DEC-200', 7, 1 UNION ALL
    SELECT 'ZK-DEC-200', 9, 1 UNION ALL
    SELECT 'ZK-HON-200', 1, 1 UNION ALL
    SELECT 'ZK-HON-200', 7, 1 UNION ALL
    SELECT 'ZK-HON-200', 9, 1 UNION ALL
    SELECT 'ZK-WB-200', 1, 1 UNION ALL
    SELECT 'ZK-WB-200', 7, 1 UNION ALL
    SELECT 'ZK-WB-200', 9, 1 UNION ALL
    SELECT 'ZK-BB-200', 1, 1 UNION ALL
    SELECT 'ZK-BB-200', 7, 1 UNION ALL
    SELECT 'ZK-BB-200', 9, 1 UNION ALL

    -- Chocosticki (4 SKU): folia (2) + karton wysyłkowy mały (7) + taśma papierowa (9)
    SELECT 'ZK-DP-02', 2, 1 UNION ALL
    SELECT 'ZK-DP-02', 7, 1 UNION ALL
    SELECT 'ZK-DP-02', 9, 1 UNION ALL
    SELECT 'ZK-MWK-02', 2, 1 UNION ALL
    SELECT 'ZK-MWK-02', 7, 1 UNION ALL
    SELECT 'ZK-MWK-02', 9, 1 UNION ALL
    SELECT 'ZK-DH-02', 2, 1 UNION ALL
    SELECT 'ZK-DH-02', 7, 1 UNION ALL
    SELECT 'ZK-DH-02', 9, 1 UNION ALL
    SELECT 'ZK-RWM-02', 2, 1 UNION ALL
    SELECT 'ZK-RWM-02', 7, 1 UNION ALL
    SELECT 'ZK-RWM-02', 9, 1 UNION ALL

    -- Lizaki czekoladowe (5 SKU): folia (2) + karton wysyłkowy mały (7) + taśma papierowa (9)
    SELECT 'ZK-WSF-01', 2, 1 UNION ALL
    SELECT 'ZK-WSF-01', 7, 1 UNION ALL
    SELECT 'ZK-WSF-01', 9, 1 UNION ALL
    SELECT 'ZK-VF', 2, 1 UNION ALL
    SELECT 'ZK-VF', 7, 1 UNION ALL
    SELECT 'ZK-VF', 9, 1 UNION ALL
    SELECT 'ZK-ZN', 2, 1 UNION ALL
    SELECT 'ZK-ZN', 7, 1 UNION ALL
    SELECT 'ZK-ZN', 9, 1 UNION ALL
    SELECT 'ZK-ZWC', 2, 1 UNION ALL
    SELECT 'ZK-ZWC', 7, 1 UNION ALL
    SELECT 'ZK-ZWC', 9, 1 UNION ALL
    SELECT 'ZK-RMM', 2, 1 UNION ALL
    SELECT 'ZK-RMM', 7, 1 UNION ALL
    SELECT 'ZK-RMM', 9, 1 UNION ALL

    -- Zestawy prezentowe codzienne (3 SKU): Doypack (1) + folia chocostick/lizak (2) + folia bąbelkowa (4) + SizzlePak (6) + karton wysyłkowy duży (8) + taśma (9)
    SELECT 'ZK-GS', 1, 1 UNION ALL
    SELECT 'ZK-GS', 2, 1 UNION ALL
    SELECT 'ZK-GS', 4, 1 UNION ALL
    SELECT 'ZK-GS', 6, 1 UNION ALL
    SELECT 'ZK-GS', 8, 1 UNION ALL
    SELECT 'ZK-GS', 9, 1 UNION ALL
    SELECT 'ZK-GW', 1, 1 UNION ALL
    SELECT 'ZK-GW', 2, 1 UNION ALL
    SELECT 'ZK-GW', 4, 1 UNION ALL
    SELECT 'ZK-GW', 6, 1 UNION ALL
    SELECT 'ZK-GW', 8, 1 UNION ALL
    SELECT 'ZK-GW', 9, 1 UNION ALL
    SELECT 'ZK-RGS', 1, 1 UNION ALL
    SELECT 'ZK-RGS', 2, 1 UNION ALL
    SELECT 'ZK-RGS', 4, 1 UNION ALL
    SELECT 'ZK-RGS', 6, 1 UNION ALL
    SELECT 'ZK-RGS', 8, 1 UNION ALL
    SELECT 'ZK-RGS', 9, 1 UNION ALL

    -- Zestawy świąteczne (2 SKU): Doypack (1) + 2x folia czekolada 100g (3) + folia bąbelkowa (4) + słoik 200ml (5) + SizzlePak (6) + karton wysyłkowy duży (8) + taśma (9)
    SELECT 'Weihnacht-6323', 1, 1 UNION ALL
    SELECT 'Weihnacht-6323', 3, 2 UNION ALL
    SELECT 'Weihnacht-6323', 4, 1 UNION ALL
    SELECT 'Weihnacht-6323', 5, 1 UNION ALL
    SELECT 'Weihnacht-6323', 6, 1 UNION ALL
    SELECT 'Weihnacht-6323', 8, 1 UNION ALL
    SELECT 'Weihnacht-6323', 9, 1 UNION ALL
    SELECT 'Weihnacht-63', 1, 1 UNION ALL
    SELECT 'Weihnacht-63', 3, 2 UNION ALL
    SELECT 'Weihnacht-63', 4, 1 UNION ALL
    SELECT 'Weihnacht-63', 5, 1 UNION ALL
    SELECT 'Weihnacht-63', 6, 1 UNION ALL
    SELECT 'Weihnacht-63', 8, 1 UNION ALL
    SELECT 'Weihnacht-63', 9, 1
) AS tmp
WHERE NOT EXISTS (SELECT 1 FROM PRODUCT_PACKAGING);
