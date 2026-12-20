-- H2 自查种子数据：2 驿站 / 4 账号（admin、2 站长、2 学生、1 骑手） / 五档价 / 槽位 / 包裹
merge into station(id, name, campus, address, open_time, close_time, shelf_count) key(id) values
(1, '东区快递驿站', '东校区', '东区食堂一层', '08:00:00', '20:00:00', 6),
(2, '南区快递驿站', '南校区', '南区宿舍七号楼旁', '08:30:00', '19:30:00', 4);

-- 初始口令：admin / station1 / station2 / student1 / student2 / rider1 均为 Dd#123456（password_hash 为 bcrypt 哈希；每账号独立 salt）
merge into user(id, username, password_hash, nick_name, phone_masked, role, station_id) key(id) values
(1, 'admin', '$2a$10$c7UklTKOZcWEUTNqJRL2fuJ4SjayZSOf2IdihcWP78h8CQ6pTOkKe', '系统管理员', '138****0000', 'ADMIN', null),
(2, 'station1', '$2a$10$je0Xlrf2OQt9X3ZiIj8rEuWP8de5BpPHFxejM5Vy9KdHVczPNClnS', '东区站长', '138****0001', 'STATION', 1),
(3, 'station2', '$2a$10$xRgcpn2Rm6Wr6IHjaCqh4O9C5i7mwsjykK97ySBiNC6oLFlesP6hW', '南区站长', '138****0002', 'STATION', 2),
(4, 'student1', '$2a$10$hc3Pb1uJFXNOO0.ppM78aurBatxirzG9eCjm2if4eIwTD9H4qH6De', '学生一', '138****0003', 'STUDENT', null),
(5, 'student2', '$2a$10$s1iGnoJD4GtQmQpV5vFkVex1Kaur0FKO9XxT8JYL3jKncP/8hLKee', '学生二', '138****0004', 'STUDENT', null),
(6, 'rider1', '$2a$10$MEABNu6o91W.DilaNDotfecKvGlfv5nmSz0yt9Up.bogLiXVWQTiq', '骑手一', '138****0005', 'RIDER', 1);

merge into rider_profile(id, user_id, student_no, status, applied_at, approved_at) key(id) values
(1, 6, '2023010101', 'ACTIVE', current_timestamp, current_timestamp);

-- 今日排班：骑手 1（供 availableToday 与派发演示使用）
merge into shift(id, rider_id, day, start_time, end_time) key(id) values
(1, 1, current_date, '08:00:00', '20:00:00');

merge into slot(id, station_id, shelf_no, layer_no, position_no, status) key(id) values
(1, 1, 'A', 1, 1, 'FREE'), (2, 1, 'A', 1, 2, 'FREE'), (3, 1, 'B', 1, 1, 'FREE'),
(4, 2, 'A', 1, 1, 'FREE'), (5, 2, 'A', 1, 2, 'FREE');

merge into parcel(id, waybill_no, station_id, receiver_tail, size_tier, weight_kg, dimension_cm, fragile, protect_level, slot_id, status, inbound_at) key(id) values
(1, 'SF1000000001', 1, '0412', 'M', 2.4, '30x25x20', 0, 0, 1, 'INBOUND', current_timestamp),
(2, 'SF1000000002', 1, '0413', 'L', 12.5, '60x45x35', 0, 0, 2, 'INBOUND', current_timestamp),
(3, 'SF1000000003', 1, '0414', 'F', 1.8, '35x30x20', 1, 2, 3, 'INBOUND', current_timestamp),
(4, 'SF1000000004', 2, '1201', 'M', 1.2, '25x20x15', 0, 0, 4, 'INBOUND', current_timestamp),
(5, 'SF1000000005', 2, '1202', 'L', 9.8, '55x40x30', 0, 0, 5, 'INBOUND', current_timestamp);

merge into pricing_rule(id, station_id, tier_no, tier_price, cond_size, cond_distance, cond_fragile, effective_from) key(id) values
(1, 1, 1, 3.00, 'M', 'WITHIN_1KM', 0, '2025-01-01 00:00:00'),
(2, 1, 2, 5.00, 'M', 'CROSS_CAMPUS', 0, '2025-01-01 00:00:00'),
(3, 1, 3, 6.00, 'L', 'WITHIN_1KM', 0, '2025-01-01 00:00:00'),
(4, 1, 4, 8.00, 'L', 'CROSS_CAMPUS', 0, '2025-01-01 00:00:00'),
(5, 1, 5, 10.00, 'F', 'ANY', 1, '2025-01-01 00:00:00');

merge into task_order(id, student_id, station_id, parcel_id, building, room, size_tier, price, status, created_at) key(id) values
(1, 4, 1, 1, '3号楼', '302', 'M', 5.00, 'PENDING', current_timestamp),
(2, 5, 1, 2, '5号楼', '508', 'L', 8.00, 'PENDING', current_timestamp);

merge into message(id, user_id, type, content, is_read) key(id) values
(1, 4, 'TASK', '欢迎使用递点：自查种子数据已加载。', 0);
