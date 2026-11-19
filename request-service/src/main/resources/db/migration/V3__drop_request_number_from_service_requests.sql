-- Remove the human-friendly request_number column from service_requests.
-- Dropping the column also drops its identity sequence; the unique constraint is dropped explicitly first.
ALTER TABLE service_requests DROP CONSTRAINT IF EXISTS uq_service_requests_request_number;
ALTER TABLE service_requests DROP COLUMN IF EXISTS request_number;
