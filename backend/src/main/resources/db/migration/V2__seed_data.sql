-- Seed Roles
INSERT INTO roles (name) VALUES ('CUSTOMER'), ('EVENT_MANAGER'), ('SUPER_ADMIN');

-- Seed Users (password for all seeded accounts: "password")
INSERT INTO users (full_name, email, phone_number, password_hash, email_verified, status, referral_code) VALUES
('Aarav Sharma', 'admin@eventsphere.in', '+919810000001', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', TRUE, 'ACTIVE', 'ADMIN2026'),
('Priya Nair', 'manager@eventsphere.in', '+919810000002', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', TRUE, 'ACTIVE', 'MGR2026'),
('Rohan Verma', 'customer@eventsphere.in', '+919810000003', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', TRUE, 'ACTIVE', 'ROHAN2026');

INSERT INTO user_roles (user_id, role_id) VALUES
(1, 3), (1, 1),
(2, 2), (2, 1),
(3, 1);

INSERT INTO organizers (user_id, organization_name, description, contact_email, verified) VALUES
(2, 'EventSphere Live Productions', 'Premier live entertainment, sports, and technology conference organizer across India.', 'manager@eventsphere.in', TRUE);

-- Seed Venues across Indian Cities
INSERT INTO venues (name, address, city, state, country, total_capacity, has_assigned_seating) VALUES
('Jawaharlal Nehru Stadium', 'Pragati Vihar, Lodhi Road', 'Delhi', 'Delhi', 'India', 120, TRUE),
('Jio World Convention Centre', 'G Block, Bandra Kurla Complex', 'Mumbai', 'Maharashtra', 'India', 100, TRUE),
('Bangalore International Exhibition Centre', 'Tumkur Road, Madavara', 'Bengaluru', 'Karnataka', 'India', 500, FALSE),
('Gachibowli Indoor Stadium', 'Gachibowli, Serilingampally', 'Hyderabad', 'Telangana', 'India', 80, TRUE),
('MA Chidambaram Stadium', 'Chepauk, Triplicane', 'Chennai', 'Tamil Nadu', 'India', 1000, FALSE),
('Balewadi Sports Complex', 'Mahalunge-Balewadi', 'Pune', 'Maharashtra', 'India', 400, FALSE),
('Science City Auditorium', 'JBS Haldane Avenue', 'Kolkata', 'West Bengal', 'India', 60, TRUE),
('Tagore Theatre', 'Sector 18B', 'Chandigarh', 'Chandigarh', 'India', 60, TRUE),
('Guru Nanak Dev Auditorium', 'GT Road, Maqboolpura', 'Amritsar', 'Punjab', 'India', 300, FALSE),
('Jaipur Exhibition & Convention Centre', 'Sitapura Industrial Area', 'Jaipur', 'Rajasthan', 'India', 450, FALSE);

-- Seed Venue Sections for Assigned Seating Venues (1, 2, 4, 7, 8)
INSERT INTO venue_sections (venue_id, name, price_multiplier, row_count, seats_per_row) VALUES
(1, 'VIP Front', 1.80, 3, 10),
(1, 'Gold', 1.25, 4, 10),
(1, 'Silver', 1.00, 5, 10),
(2, 'Executive', 1.50, 4, 10),
(2, 'Standard', 1.00, 6, 10),
(4, 'Courtside', 1.60, 4, 10),
(4, 'Gallery', 1.00, 4, 10),
(7, 'Balcony', 1.30, 3, 10),
(7, 'Stalls', 1.00, 3, 10),
(8, 'Dress Circle', 1.40, 3, 10),
(8, 'Main Hall', 1.00, 3, 10);

-- Seed Promo Codes
INSERT INTO promo_codes (code, discount_percent, max_uses, active, expires_at) VALUES
('WELCOME10', 10, 500, TRUE, NOW() + INTERVAL '180 days'),
('EARLYBIRD20', 20, 200, TRUE, NOW() + INTERVAL '90 days');

-- Seed Realistic Events
INSERT INTO events (event_code, title, description, category, venue_id, venue_name, city, state, country, event_date, start_time, end_time, ticket_price, total_seats, available_seats, banner_url, organizer_id, organizer_name, assigned_seating, status, featured) VALUES
('EVT-DEL-001', 'Arijit Singh Live in Concert — Delhi', 'Experience an unforgettable evening of soulful melodies and chart-topping hits under the stars at Jawaharlal Nehru Stadium.', 'Concert', 1, 'Jawaharlal Nehru Stadium', 'Delhi', 'Delhi', 'India', CURRENT_DATE + 25, '19:00:00', '22:30:00', 2499.00, 120, 120, 'https://images.unsplash.com/photo-1540039155733-5bb30b53aa14?auto=format&fit=crop&w=1200&q=80', 2, 'EventSphere Live Productions', TRUE, 'PUBLISHED', TRUE),
('EVT-MUM-002', 'India FinTech & AI Summit 2027', 'Keynotes, panel discussions, and networking with 50+ CTOs, founders, and venture leaders shaping India''s AI and fintech ecosystem.', 'Technology', 2, 'Jio World Convention Centre', 'Mumbai', 'Maharashtra', 'India', CURRENT_DATE + 18, '09:30:00', '18:00:00', 3999.00, 100, 100, 'https://images.unsplash.com/photo-1540575467063-178a50c2df87?auto=format&fit=crop&w=1200&q=80', 2, 'EventSphere Live Productions', TRUE, 'PUBLISHED', TRUE),
('EVT-BLR-003', 'Bengaluru Cloud & DevOps Con', 'Hands-on workshops, Kubernetes deep-dives, and architecture sessions for senior engineers and platform teams.', 'Conference', 3, 'Bangalore International Exhibition Centre', 'Bengaluru', 'Karnataka', 'India', CURRENT_DATE + 32, '09:00:00', '17:30:00', 1999.00, 500, 500, 'https://images.unsplash.com/photo-1505373877841-8d25f7d46678?auto=format&fit=crop&w=1200&q=80', 2, 'EventSphere Live Productions', FALSE, 'PUBLISHED', TRUE),
('EVT-HYD-004', 'Pro Badminton Premier League Finals', 'Watch India''s top shuttlers battle for the championship trophy in an electrifying indoor arena.', 'Sports', 4, 'Gachibowli Indoor Stadium', 'Hyderabad', 'Telangana', 'India', CURRENT_DATE + 14, '17:00:00', '21:30:00', 1299.00, 80, 80, 'https://images.unsplash.com/photo-1626224583764-f87db24ac4ea?auto=format&fit=crop&w=1200&q=80', 2, 'EventSphere Live Productions', TRUE, 'PUBLISHED', FALSE),
('EVT-CHE-005', 'Chennai Super T20 Clash', 'High-voltage T20 cricket action under floodlights at the iconic Chepauk stadium.', 'Sports', 5, 'MA Chidambaram Stadium', 'Chennai', 'Tamil Nadu', 'India', CURRENT_DATE + 20, '19:30:00', '23:00:00', 1500.00, 1000, 1000, 'https://images.unsplash.com/photo-1531415074968-036ba1b575da?auto=format&fit=crop&w=1200&q=80', 2, 'EventSphere Live Productions', FALSE, 'PUBLISHED', TRUE),
('EVT-PUN-006', 'Pune Startup & SaaS Founders Meetup', 'Pitch sessions, founder fireside chats, and investor office hours for early-stage B2B SaaS builders.', 'Workshop', 6, 'Balewadi Sports Complex', 'Pune', 'Maharashtra', 'India', CURRENT_DATE + 10, '10:00:00', '16:00:00', 499.00, 400, 400, 'https://images.unsplash.com/photo-1515187029135-18ee286d815b?auto=format&fit=crop&w=1200&q=80', 2, 'EventSphere Live Productions', FALSE, 'PUBLISHED', FALSE),
('EVT-KOL-007', 'Tagore & Modern Indian Theatre Night', 'A curated theatrical showcase celebrating classic Bengali and contemporary Indian stagecraft.', 'Theatre', 7, 'Science City Auditorium', 'Kolkata', 'West Bengal', 'India', CURRENT_DATE + 22, '18:30:00', '21:00:00', 799.00, 60, 60, 'https://images.unsplash.com/photo-1503095396549-807759245b35?auto=format&fit=crop&w=1200&q=80', 2, 'EventSphere Live Productions', TRUE, 'PUBLISHED', FALSE),
('EVT-CHD-008', 'Chandigarh Classical & Sufi Evening', 'An intimate evening of Hindustani classical ragas and Sufi qawwali at Tagore Theatre.', 'Entertainment', 8, 'Tagore Theatre', 'Chandigarh', 'Chandigarh', 'India', CURRENT_DATE + 28, '19:00:00', '21:45:00', 999.00, 60, 60, 'https://images.unsplash.com/photo-1511671782779-c97d3d27a1d4?auto=format&fit=crop&w=1200&q=80', 2, 'EventSphere Live Productions', TRUE, 'PUBLISHED', FALSE),
('EVT-ASR-009', 'Amritsar Youth & Cultural Fest', 'Three-day celebration of Punjabi folk music, bhangra, culinary pop-ups, and college talent.', 'Festival', 9, 'Guru Nanak Dev Auditorium', 'Amritsar', 'Punjab', 'India', CURRENT_DATE + 35, '11:00:00', '22:00:00', 399.00, 300, 300, 'https://images.unsplash.com/photo-1533174072545-7a4b6ad7a6c3?auto=format&fit=crop&w=1200&q=80', 2, 'EventSphere Live Productions', FALSE, 'PUBLISHED', FALSE),
('EVT-JAI-010', 'Jaipur Design & Architecture Symposium', 'Free community symposium exploring heritage conservation, sustainable urbanism, and modern craft.', 'Education', 10, 'Jaipur Exhibition & Convention Centre', 'Jaipur', 'Rajasthan', 'India', CURRENT_DATE + 40, '10:00:00', '17:00:00', 0.00, 450, 450, 'https://images.unsplash.com/photo-1475721027785-f74eccf877e2?auto=format&fit=crop&w=1200&q=80', 2, 'EventSphere Live Productions', FALSE, 'PUBLISHED', FALSE);
