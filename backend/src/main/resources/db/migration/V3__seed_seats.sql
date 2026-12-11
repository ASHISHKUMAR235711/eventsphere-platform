-- Populate physical seats for assigned-seating venues and event_seats for assigned-seating events
DO $$
DECLARE
    sec RECORD;
    r INT;
    s INT;
    row_lbl TEXT;
    seat_lbl TEXT;
    new_seat_id BIGINT;
    evt RECORD;
    st RECORD;
BEGIN
    FOR sec IN SELECT vs.*, v.id AS v_id FROM venue_sections vs JOIN venues v ON vs.venue_id = v.id WHERE v.has_assigned_seating = TRUE LOOP
        FOR r IN 1..sec.row_count LOOP
            row_lbl := CHR(64 + r);
            FOR s IN 1..sec.seats_per_row LOOP
                seat_lbl := SUBSTRING(sec.name, 1, 1) || '-' || row_lbl || s;
                INSERT INTO seats (venue_id, section_id, row_label, seat_number, seat_label, accessible)
                VALUES (sec.v_id, sec.id, row_lbl, s, seat_lbl, (r = 1 AND s <= 2))
                ON CONFLICT DO NOTHING;
            END LOOP;
        END LOOP;
    END LOOP;

    FOR evt IN SELECT * FROM events WHERE assigned_seating = TRUE LOOP
        FOR st IN
            SELECT s.id AS seat_id, s.seat_label, vs.name AS section_name, vs.price_multiplier
            FROM seats s
            JOIN venue_sections vs ON s.section_id = vs.id
            WHERE s.venue_id = evt.venue_id
        LOOP
            INSERT INTO event_seats (event_id, seat_id, seat_label, section_name, price, status)
            VALUES (evt.id, st.seat_id, st.seat_label, st.section_name, ROUND(evt.ticket_price * st.price_multiplier, 2), 'AVAILABLE')
            ON CONFLICT DO NOTHING;
        END LOOP;
    END LOOP;
END $$;
