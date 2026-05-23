CREATE TABLE IF NOT EXISTS restaurant (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    category VARCHAR(50) NOT NULL,
    cuisine VARCHAR(100),
    avg_price DECIMAL(10,2),
    rating DECIMAL(2,1) DEFAULT 4.5,
    address VARCHAR(255),
    latitude DECIMAL(10,7),
    longitude DECIMAL(10,7),
    tags VARCHAR(255),
    image_url VARCHAR(255),
    opening_time VARCHAR(10),
    closing_time VARCHAR(10),
    has_queue BOOLEAN DEFAULT FALSE,
    queue_wait_minutes INT DEFAULT 0,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS restaurant_seat (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    restaurant_id BIGINT NOT NULL,
    seat_date DATE NOT NULL,
    time_slot VARCHAR(20) NOT NULL,
    total_seats INT NOT NULL DEFAULT 20,
    booked_seats INT NOT NULL DEFAULT 0,
    available_seats INT GENERATED ALWAYS AS (total_seats - booked_seats),
    FOREIGN KEY (restaurant_id) REFERENCES restaurant(id)
);

CREATE TABLE IF NOT EXISTS activity (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    category VARCHAR(50) NOT NULL,
    scene_tags VARCHAR(100),
    address VARCHAR(255),
    latitude DECIMAL(10,7),
    longitude DECIMAL(10,7),
    duration_minutes INT NOT NULL DEFAULT 120,
    price DECIMAL(10,2),
    rating DECIMAL(2,1) DEFAULT 4.5,
    image_url VARCHAR(255),
    min_age INT DEFAULT 0,
    max_capacity INT DEFAULT 100,
    opening_time VARCHAR(10),
    closing_time VARCHAR(10),
    description VARCHAR(500),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS activity_ticket (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    activity_id BIGINT NOT NULL,
    ticket_date DATE NOT NULL,
    time_slot VARCHAR(20) NOT NULL,
    total_tickets INT NOT NULL DEFAULT 50,
    sold_tickets INT NOT NULL DEFAULT 0,
    available_tickets INT GENERATED ALWAYS AS (total_tickets - sold_tickets),
    FOREIGN KEY (activity_id) REFERENCES activity(id)
);

CREATE TABLE IF NOT EXISTS plan (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    plan_name VARCHAR(200),
    scene_type VARCHAR(20) NOT NULL,
    user_input TEXT NOT NULL,
    total_duration_minutes INT NOT NULL,
    start_time VARCHAR(10),
    end_time VARCHAR(10),
    total_price DECIMAL(10,2) DEFAULT 0,
    status VARCHAR(20) DEFAULT 'DRAFT',
    share_code VARCHAR(36),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS plan_item (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    plan_id BIGINT NOT NULL,
    item_type VARCHAR(20) NOT NULL,
    ref_id BIGINT NOT NULL,
    item_name VARCHAR(200) NOT NULL,
    start_time VARCHAR(10),
    end_time VARCHAR(10),
    duration_minutes INT,
    price DECIMAL(10,2) DEFAULT 0,
    sort_order INT DEFAULT 0,
    status VARCHAR(20) DEFAULT 'PENDING',
    notes VARCHAR(500),
    FOREIGN KEY (plan_id) REFERENCES plan(id)
);

CREATE TABLE IF NOT EXISTS plan_order (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    plan_id BIGINT NOT NULL,
    plan_item_id BIGINT,
    order_type VARCHAR(20) NOT NULL,
    ref_id BIGINT NOT NULL,
    quantity INT DEFAULT 1,
    total_price DECIMAL(10,2),
    status VARCHAR(20) DEFAULT 'PENDING',
    confirm_code VARCHAR(50),
    error_msg VARCHAR(500),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (plan_id) REFERENCES plan(id)
);

CREATE TABLE IF NOT EXISTS plan_share (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    plan_id BIGINT NOT NULL,
    share_code VARCHAR(36) NOT NULL UNIQUE,
    shared_by VARCHAR(50),
    shared_to VARCHAR(50),
    status VARCHAR(20) DEFAULT 'PENDING',
    feedback VARCHAR(500),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (plan_id) REFERENCES plan(id)
);