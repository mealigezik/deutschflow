-- Verified using two synthetic, isolated users in a rolled-back transaction and applied 2026-12-07.
-- Does not remove any existing data when installed. Deleting a confirmed auth account
-- must also delete that account's legacy migration copy in the same DB transaction.
BEGIN;
CREATE FUNCTION deutschakademie_private.remove_legacy_transfer_on_account_delete()
RETURNS trigger
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = ''
AS $function$
BEGIN
  IF OLD.email IS NOT NULL AND OLD.email_confirmed_at IS NOT NULL
     AND NOT EXISTS (
       SELECT 1 FROM auth.users AS u
       WHERE pg_catalog.lower(u.email)=pg_catalog.lower(OLD.email)
         AND u.email_confirmed_at IS NOT NULL
     ) THEN
    DELETE FROM deutschakademie_private.transfer AS t
    WHERE t.email=pg_catalog.lower(OLD.email);
  END IF;
  RETURN OLD;
END;
$function$;
REVOKE ALL ON FUNCTION deutschakademie_private.remove_legacy_transfer_on_account_delete() FROM PUBLIC, anon, authenticated;
CREATE TRIGGER deutschakademie_remove_legacy_transfer
AFTER DELETE ON auth.users
FOR EACH ROW EXECUTE FUNCTION deutschakademie_private.remove_legacy_transfer_on_account_delete();
COMMIT;
-- Rollback (only if needed): DROP TRIGGER deutschakademie_remove_legacy_transfer ON auth.users;
-- DROP FUNCTION deutschakademie_private.remove_legacy_transfer_on_account_delete();
