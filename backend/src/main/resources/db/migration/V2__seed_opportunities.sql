-- V2__seed_opportunities.sql
-- SmartInvest AI Agent - Seed Opportunity Data (Phase 2, Milestone 2)

INSERT INTO opportunities (code, name, description, unit_price, units_left, expected_return_percent, risk_level, lock_in_months, exit_conditions)
VALUES
    ('OPP-101', 'Bengaluru Cold Storage Fund', NULL, 25000.00, 40, '9-11', 'Low', 24, 'Units can be sold back only after the lock-in, subject to buyer availability.'),
    ('OPP-102', 'Vintage Whisky Cask Pool', NULL, 50000.00, 3, '12-16', 'Medium', 60, 'No early exit.'),
    ('OPP-103', 'Indie Film Slate 2027', NULL, 10000.00, 500, '0-30', 'High', 36, 'Returns depend on box office. Capital can be lost.')
ON CONFLICT (code) DO NOTHING;
