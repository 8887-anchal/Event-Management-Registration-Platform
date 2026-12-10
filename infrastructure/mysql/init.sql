-- ==========================================================
-- EventSphere MySQL Multi-Service Database Initialization
-- Clean Database-per-Service isolation
-- ==========================================================

CREATE DATABASE IF NOT EXISTS eventhub_auth
  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

CREATE DATABASE IF NOT EXISTS eventhub_events
  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

CREATE DATABASE IF NOT EXISTS eventhub_registrations
  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

CREATE DATABASE IF NOT EXISTS eventhub_notifications
  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

GRANT ALL PRIVILEGES ON eventhub_auth.* TO 'eventhub_user'@'%';
GRANT ALL PRIVILEGES ON eventhub_events.* TO 'eventhub_user'@'%';
GRANT ALL PRIVILEGES ON eventhub_registrations.* TO 'eventhub_user'@'%';
GRANT ALL PRIVILEGES ON eventhub_notifications.* TO 'eventhub_user'@'%';
FLUSH PRIVILEGES;
