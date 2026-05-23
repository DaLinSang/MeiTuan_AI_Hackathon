-- 餐厅数据
INSERT INTO restaurant (name, category, cuisine, avg_price, rating, address, latitude, longitude, tags, image_url, opening_time, closing_time, has_queue, queue_wait_minutes) VALUES
('欢乐亲子餐厅', 'family', '中西融合', 128.00, 4.7, '朝阳区光华路9号', 39.9219, 116.4435, '亲子,儿童餐,游乐区', '/images/restaurant_family1.jpg', '10:00', '21:00', false, 0),
('绿色轻食馆', 'healthy', '轻食沙拉', 88.00, 4.5, '朝阳区建国路88号', 39.9087, 116.4716, '低卡,减肥餐,有机', '/images/restaurant_healthy1.jpg', '11:00', '21:30', false, 0),
('蜀味川香', 'chinese', '川菜', 98.00, 4.6, '朝阳区望京街10号', 39.9952, 116.4838, '麻辣,聚餐,包厢', '/images/restaurant_sichuan.jpg', '10:30', '22:00', true, 15),
('炭火烤肉坊', 'bbq', '韩式烤肉', 138.00, 4.4, '朝阳区三里屯路19号', 39.9328, 116.4551, '烤肉,聚会,4人桌', '/images/restaurant_bbq.jpg', '11:00', '23:00', true, 25),
('粤式茶餐厅', 'dimsum', '粤菜点心', 108.00, 4.6, '朝阳区工体北路8号', 39.9388, 116.4513, '点心,精致,家庭', '/images/restaurant_dimsum.jpg', '09:00', '21:30', false, 0),
('海底捞火锅', 'hotpot', '火锅', 148.00, 4.8, '朝阳区青年路12号', 39.9213, 116.5197, '火锅,聚会,服务好', '/images/restaurant_hotpot.jpg', '10:00', '02:00', true, 30),
('日式居酒屋', 'japanese', '日料', 168.00, 4.5, '朝阳区麦子店街6号', 39.9456, 116.4698, '日料,精致,4人', '/images/restaurant_japanese.jpg', '11:30', '23:00', false, 0),
('必胜客欢乐餐厅', 'family', '披萨意面', 98.00, 4.3, '朝阳区东三环中路18号', 39.9139, 116.4625, '亲子,披萨,儿童套餐', '/images/restaurant_pizza.jpg', '10:00', '22:00', false, 0);

-- 餐厅座位数据（本周六）
INSERT INTO restaurant_seat (restaurant_id, seat_date, time_slot, total_seats, booked_seats) VALUES
(1, DATEADD('DAY', 1, CURRENT_DATE), '11:00-13:00', 30, 8),
(1, DATEADD('DAY', 1, CURRENT_DATE), '17:00-19:00', 30, 12),
(2, DATEADD('DAY', 1, CURRENT_DATE), '11:00-13:00', 20, 5),
(2, DATEADD('DAY', 1, CURRENT_DATE), '17:00-19:00', 20, 3),
(3, DATEADD('DAY', 1, CURRENT_DATE), '11:00-13:00', 25, 10),
(3, DATEADD('DAY', 1, CURRENT_DATE), '17:00-19:00', 25, 18),
(4, DATEADD('DAY', 1, CURRENT_DATE), '11:00-13:00', 20, 8),
(4, DATEADD('DAY', 1, CURRENT_DATE), '17:00-19:00', 20, 19),
(5, DATEADD('DAY', 1, CURRENT_DATE), '11:00-13:00', 25, 6),
(5, DATEADD('DAY', 1, CURRENT_DATE), '17:00-19:00', 25, 7),
(6, DATEADD('DAY', 1, CURRENT_DATE), '11:00-13:00', 30, 15),
(6, DATEADD('DAY', 1, CURRENT_DATE), '17:00-19:00', 30, 28),
(7, DATEADD('DAY', 1, CURRENT_DATE), '17:00-19:00', 15, 10),
(8, DATEADD('DAY', 1, CURRENT_DATE), '11:00-13:00', 25, 5),
(8, DATEADD('DAY', 1, CURRENT_DATE), '17:00-19:00', 25, 8);

-- 活动数据
INSERT INTO activity (name, category, scene_tags, address, latitude, longitude, duration_minutes, price, rating, image_url, min_age, max_capacity, opening_time, closing_time, description) VALUES
('欢乐谷亲子乐园', 'theme_park', 'family,kids', '朝阳区东四环小武基北路', 39.8684, 116.4997, 180, 220.00, 4.6, '/images/activity_park.jpg', 3, 500, '09:30', '17:30', '大型亲子主题乐园，设有儿童专区、家庭互动体验区'),
('朝阳公园泛舟', 'outdoor', 'family,friends,relax', '朝阳区朝阳公园南路1号', 39.9412, 116.4805, 90, 60.00, 4.5, '/images/activity_boat.jpg', 0, 200, '09:00', '17:00', '湖面泛舟，适合家庭和好友，有脚踏船和电动船可选'),
('梵高星空艺术馆', 'exhibition', 'friends,couple,culture', '朝阳区酒仙桥路4号', 39.9815, 116.4947, 120, 128.00, 4.7, '/images/activity_art.jpg', 0, 300, '10:00', '18:00', '沉浸式光影艺术展，拍照打卡圣地，适合朋友同游'),
('蓝色港湾儿童乐园', 'kids', 'family,kids', '朝阳区朝阳公园路6号', 39.9496, 116.4760, 120, 168.00, 4.5, '/images/activity_kids.jpg', 2, 150, '10:00', '19:00', '室内儿童乐园，海洋球池、攀爬架、亲子手工区'),
('南锣鼓巷CityWalk', 'walking', 'friends,culture,food', '东城区南锣鼓巷', 39.9381, 116.4039, 120, 0.00, 4.8, '/images/activity_walk.jpg', 0, 999, '00:00', '23:59', '老北京胡同漫步，小吃街、文创店、咖啡馆，感受京城烟火气'),
('三里屯购物休闲', 'shopping', 'friends,couple', '朝阳区三里屯太古里', 39.9328, 116.4551, 120, 0.00, 4.6, '/images/activity_shopping.jpg', 0, 999, '10:00', '22:00', '潮流购物街区，品牌旗舰店、网红打卡点、露天咖啡'),
('亲子烘焙体验课', 'workshop', 'family,kids', '朝阳区青年路7号', 39.9215, 116.5195, 90, 198.00, 4.8, '/images/activity_baking.jpg', 4, 20, '10:00', '18:00', '亲子烘焙课程，制作蛋糕甜点，培养动手能力'),
('密室逃脱4人组', 'escape_room', 'friends', '朝阳区望京SOHO T2', 39.9959, 116.4830, 90, 168.00, 4.6, '/images/activity_escape.jpg', 12, 30, '10:00', '22:00', '4人主题密室逃脱，悬疑推理、团队协作'),
('万达影城IMAX', 'movie', 'family,friends,couple', '朝阳区建国路93号万达广场', 39.9097, 116.4712, 150, 80.00, 4.4, '/images/activity_cinema.jpg', 0, 300, '09:00', '23:00', 'IMAX巨幕影厅，最新大片放映'),
('CGV影城', 'movie', 'family,friends', '朝阳区将台路甲2号', 39.9760, 116.4920, 150, 70.00, 4.5, '/images/activity_cinema2.jpg', 0, 250, '09:00', '23:00', '高端影城，舒适座椅，适合家庭和好友观影');

-- 活动票务数据（本周六）
INSERT INTO activity_ticket (activity_id, ticket_date, time_slot, total_tickets, sold_tickets) VALUES
(1, DATEADD('DAY', 1, CURRENT_DATE), '10:00-13:00', 200, 80),
(1, DATEADD('DAY', 1, CURRENT_DATE), '13:00-16:00', 200, 50),
(2, DATEADD('DAY', 1, CURRENT_DATE), '13:00-14:30', 50, 15),
(2, DATEADD('DAY', 1, CURRENT_DATE), '15:00-16:30', 50, 20),
(3, DATEADD('DAY', 1, CURRENT_DATE), '10:00-12:00', 100, 30),
(3, DATEADD('DAY', 1, CURRENT_DATE), '13:00-15:00', 100, 20),
(3, DATEADD('DAY', 1, CURRENT_DATE), '15:30-17:30', 100, 10),
(4, DATEADD('DAY', 1, CURRENT_DATE), '10:00-12:00', 50, 15),
(4, DATEADD('DAY', 1, CURRENT_DATE), '13:00-15:00', 50, 10),
(4, DATEADD('DAY', 1, CURRENT_DATE), '15:00-17:00', 50, 20),
(7, DATEADD('DAY', 1, CURRENT_DATE), '14:00-15:30', 15, 8),
(7, DATEADD('DAY', 1, CURRENT_DATE), '16:00-17:30', 15, 3),
(8, DATEADD('DAY', 1, CURRENT_DATE), '13:00-14:30', 10, 3),
(8, DATEADD('DAY', 1, CURRENT_DATE), '15:00-16:30', 10, 6),
(9, DATEADD('DAY', 1, CURRENT_DATE), '14:00-16:30', 150, 40),
(9, DATEADD('DAY', 1, CURRENT_DATE), '17:00-19:30', 150, 80),
(10, DATEADD('DAY', 1, CURRENT_DATE), '14:30-17:00', 120, 30),
(10, DATEADD('DAY', 1, CURRENT_DATE), '17:30-20:00', 120, 60);