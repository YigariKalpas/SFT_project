-- H2 兼容建表（MySQL 模式）；与 schema.sql 表与约束一致，索引单独建
create table if not exists user(
  id bigint auto_increment primary key, username varchar(32) not null unique, password_hash varchar(64) not null,
  nick_name varchar(64), phone_masked varchar(32), role varchar(16) not null, station_id bigint, open_id varchar(64),
  created_at datetime not null default current_timestamp);
create table if not exists address(
  id bigint auto_increment primary key, user_id bigint not null, building varchar(32) not null, room varchar(16) not null,
  is_default tinyint not null default 0, note varchar(128));
create table if not exists rider_profile(
  id bigint auto_increment primary key, user_id bigint not null, student_no varchar(32) not null,
  status varchar(16) not null default 'PENDING', reject_reason varchar(255),
  applied_at datetime not null default current_timestamp, approved_at datetime);
create table if not exists shift(
  id bigint auto_increment primary key, rider_id bigint not null, day date not null, start_time time not null, end_time time not null);
create table if not exists station(
  id bigint auto_increment primary key, name varchar(64) not null, campus varchar(32), address varchar(255),
  open_time time, close_time time, shelf_count int);
create table if not exists slot(
  id bigint auto_increment primary key, station_id bigint not null, shelf_no varchar(8), layer_no int, position_no int,
  status varchar(16) not null default 'FREE', parcel_id bigint, occupied_at datetime, unique (parcel_id));
create table if not exists parcel(
  id bigint auto_increment primary key, waybill_no varchar(32) not null, station_id bigint not null, receiver_tail varchar(4) not null,
  size_tier char(1) not null, weight_kg decimal(5,1) not null, dimension_cm varchar(16), fragile tinyint not null default 0,
  protect_level tinyint default 0, slot_id bigint, pickup_code_hash varchar(64), status varchar(16) not null default 'INBOUND',
  inbound_at datetime not null default current_timestamp, picked_at datetime, unique (station_id, waybill_no));
create table if not exists batch(
  id bigint auto_increment primary key, station_id bigint not null, window_start datetime not null, window_end datetime not null,
  task_count int not null default 0, capacity_score int not null default 0, status varchar(16) not null default 'GENERATED',
  created_at datetime not null default current_timestamp, unique (station_id, window_start));
create table if not exists task_order(
  id bigint auto_increment primary key, student_id bigint not null, rider_id bigint, station_id bigint not null, batch_id bigint, parcel_id bigint,
  building varchar(32) not null, room varchar(16) not null, size_tier char(1) not null, price decimal(10,2) not null,
  status varchar(16) not null default 'PENDING', version int not null default 0, reassign_count int not null default 0,
  ack_deadline datetime, dispatched_at datetime, accepted_at datetime, delivered_at datetime, confirmed_at datetime,
  created_at datetime not null default current_timestamp, unique (parcel_id));
create table if not exists pricing_rule(
  id bigint auto_increment primary key, station_id bigint not null, tier_no tinyint not null, tier_price decimal(6,2) not null,
  cond_size varchar(16) not null, cond_distance varchar(16) not null, cond_fragile tinyint not null default 0,
  effective_from datetime not null, effective_to datetime);
create table if not exists workday(
  id bigint auto_increment primary key, rider_id bigint not null, day date not null,
  total_weight_kg decimal(7,1) not null, task_count int not null, status varchar(8) not null default 'VALID',
  created_at datetime not null default current_timestamp, unique (rider_id, day));
create table if not exists settlement(
  id bigint auto_increment primary key, rider_id bigint not null, month char(7) not null, valid_days int not null,
  daily_rate decimal(6,2) not null default 100.00, total_amount decimal(10,2) not null, capped tinyint not null default 0,
  status varchar(24) not null default 'PENDING_CONFIRM', generated_at datetime not null default current_timestamp, settled_at datetime,
  unique (rider_id, month));
create table if not exists status_flow(
  id bigint auto_increment primary key, biz_type varchar(16) not null, biz_id bigint not null, from_status varchar(32),
  to_status varchar(32) not null, operator varchar(64) not null, reason varchar(255), created_at datetime not null default current_timestamp);
create table if not exists message(
  id bigint auto_increment primary key, user_id bigint not null, type varchar(16) not null, content varchar(500) not null,
  is_read tinyint not null default 0, created_at datetime not null default current_timestamp);
create index if not exists idx_task_pending on task_order(status, station_id, created_at);
create index if not exists idx_task_rider on task_order(rider_id, status);
