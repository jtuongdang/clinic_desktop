-- Session expiry uses SESSION_IDLE_TIMEOUT_MINUTES and SESSION_ABSOLUTE_TIMEOUT_HOURS.
-- Retire the unused setting without changing either active session timeout.
-- Keep its old value for history; configuration readers exclude soft-deleted rows.
UPDATE dbo.ThamSoHeThong
SET isDeleted = 1,
    deletedAt = SYSUTCDATETIME(),
    updatedAt = SYSUTCDATETIME(),
    version = version + 1
WHERE maThamSo = 'AUTO_LOGOUT_MINUTES'
  AND isDeleted = 0;
