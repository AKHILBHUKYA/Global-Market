-- Idempotent local showcase catalog. Uses stable demo IDs and only creates missing rows.
INSERT INTO product_category (category_id, name, description, sort_order, status) VALUES
('d1000000-0000-4000-8000-000000000001','Everyday objects','Useful objects chosen for daily rituals.',1,'ACTIVE'),
('d1000000-0000-4000-8000-000000000002','Personal essentials','Personal goods from considered makers.',2,'ACTIVE'),
('d1000000-0000-4000-8000-000000000003','Studio finds','Thoughtful design and creative tools.',3,'ACTIVE'),
('d1000000-0000-4000-8000-000000000004','Thoughtful goods','Distinctive finds from around the world.',4,'ACTIVE')
ON CONFLICT (category_id) DO NOTHING;

INSERT INTO product (product_id,name,description,sku,price,stock_quantity,status,image_url) VALUES
('d2000000-0000-4000-8000-000000000001','Everyday Runner','A considered everyday sneaker with a clean profile and comfortable finish.','GM-DEMO-RUNNER',89.00,18,'ACTIVE','https://images.unsplash.com/photo-1542291026-7eec264c27ff?auto=format&fit=crop&w=3840&q=90'),
('d2000000-0000-4000-8000-000000000002','City Carryall','A versatile carryall designed for daily movement and weekend travel.','GM-DEMO-CARRYALL',128.00,12,'ACTIVE','https://images.unsplash.com/photo-1548036328-c9fa89d128fa?auto=format&fit=crop&w=3840&q=90'),
('d2000000-0000-4000-8000-000000000003','Studio Timepiece','A minimal watch that brings clear design to the everyday.','GM-DEMO-TIMEPIECE',146.00,9,'ACTIVE','https://images.unsplash.com/photo-1523275335684-37898b6baf30?auto=format&fit=crop&w=3840&q=90'),
('d2000000-0000-4000-8000-000000000004','Weekend Layers','Easy layers with an expressive silhouette for changing plans.','GM-DEMO-LAYERS',112.00,15,'ACTIVE','https://images.unsplash.com/photo-1529139574466-a303027c1d8b?auto=format&fit=crop&w=3840&q=90'),
('d2000000-0000-4000-8000-000000000005','Maker Notebook','A durable notebook for ideas, lists, and small beginnings.','GM-DEMO-NOTEBOOK',24.00,32,'ACTIVE','https://images.unsplash.com/photo-1517842645767-c639042777db?auto=format&fit=crop&w=3840&q=90'),
('d2000000-0000-4000-8000-000000000006','Sculpted Table Light','A warm, sculptural accent for a calm evening at home.','GM-DEMO-TABLELIGHT',174.00,7,'ACTIVE','https://images.unsplash.com/photo-1507473885765-e6ed057f782c?auto=format&fit=crop&w=3840&q=90'),
('d2000000-0000-4000-8000-000000000007','Market Tote','A practical carryall with room for the finds along the way.','GM-DEMO-TOTE',42.00,25,'ACTIVE','https://images.unsplash.com/photo-1590874103328-eac38a683ce7?auto=format&fit=crop&w=3840&q=90'),
('d2000000-0000-4000-8000-000000000008','Everyday Frames','Lightweight frames with a timeless, understated shape.','GM-DEMO-FRAMES',76.00,11,'ACTIVE','https://images.unsplash.com/photo-1511499767150-a48a237f0083?auto=format&fit=crop&w=3840&q=90')
ON CONFLICT (sku) DO NOTHING;

INSERT INTO product_category_member (id,product_id,category_id)
SELECT gen_random_uuid(), p.product_id, c.category_id
FROM (VALUES
('GM-DEMO-RUNNER','Everyday objects'),('GM-DEMO-CARRYALL','Personal essentials'),
('GM-DEMO-TIMEPIECE','Studio finds'),('GM-DEMO-LAYERS','Personal essentials'),
('GM-DEMO-NOTEBOOK','Studio finds'),('GM-DEMO-TABLELIGHT','Everyday objects'),
('GM-DEMO-TOTE','Thoughtful goods'),('GM-DEMO-FRAMES','Personal essentials')
) AS seed(sku,category_name)
JOIN product p ON p.sku=seed.sku
JOIN product_category c ON c.name=seed.category_name
ON CONFLICT (product_id,category_id) DO NOTHING;
