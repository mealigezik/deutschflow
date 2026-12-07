-- Pending operator confirmation. Do not run automatically.
-- Restrict event trigger to its internal use. Existing trigger remains active.
REVOKE EXECUTE ON FUNCTION public.rls_auto_enable() FROM PUBLIC, anon, authenticated;
-- Remove legacy import data only when its matching auth account is explicitly deleted.
CREATE OR REPLACE FUNCTION deutschakademie_private.erase_legacy_transfer_on_account_delete()
RETURNS trigger LANGUAGE plpgsql SECURITY DEFINER SET search_path = '' AS $$
BEGIN
  IF OLD.email IS NOT NULL AND OLD.email_confirmed_at IS NOT NULL THEN
    DELETE FROM deutschakademie_private.transfer WHERE lower(email) = lower(OLD.email);
  END IF;
  RETURN OLD;
END;
$$;
REVOKE ALL ON FUNCTION deutschakademie_private.erase_legacy_transfer_on_account_delete() FROM PUBLIC, anon, authenticated;
DROP TRIGGER IF EXISTS deutschflow_erase_legacy_transfer ON auth.users;
CREATE TRIGGER deutschflow_erase_legacy_transfer BEFORE DELETE ON auth.users FOR EACH ROW EXECUTE FUNCTION deutschakademie_private.erase_legacy_transfer_on_account_delete();