import { createClient } from "https://esm.sh/@supabase/supabase-js@2";

const supabaseUrl = Deno.env.get("SUPABASE_URL")!;
const serviceRoleKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")!;
const deletionEnabled = Deno.env.get("ACCOUNT_DELETION_ENABLED") === "true";

const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers":
    "authorization, x-client-info, apikey, content-type",
  "Access-Control-Allow-Methods": "POST, OPTIONS",
};

function jsonResponse(data: unknown, status = 200) {
  return new Response(JSON.stringify(data), {
    status,
    headers: { ...corsHeaders, "Content-Type": "application/json" },
  });
}

Deno.serve(async (req: Request) => {
  if (req.method === "OPTIONS") {
    return new Response("ok", { headers: corsHeaders });
  }

  if (req.method !== "POST") {
    return jsonResponse({ error: "Method not allowed" }, 405);
  }

  // Production audit, deployment and end-to-end QA complete hone tak disabled.
  if (!deletionEnabled) {
    return jsonResponse({
      error: "Account deletion is temporarily unavailable. Please contact support.",
      code: "ACCOUNT_DELETION_DISABLED",
    }, 503);
  }

  try {
    const authHeader = req.headers.get("Authorization") ?? "";
    const accessToken = authHeader.replace(/^Bearer\s+/i, "").trim();

    if (!accessToken) {
      return jsonResponse({ error: "Authentication required." }, 401);
    }

    // Service-role key sirf Edge Function ke server environment mein rahegi.
    const adminClient = createClient(supabaseUrl, serviceRoleKey, {
      auth: { autoRefreshToken: false, persistSession: false },
    });

    // JWT ko Auth server se verify karein; client-supplied user ID use na karein.
    const {
      data: { user },
      error: userError,
    } = await adminClient.auth.getUser(accessToken);

    if (userError || !user) {
      return jsonResponse({ error: "Invalid or expired session." }, 401);
    }

    // हाल में login/re-authentication अनिवार्य रखें।
    const lastSignInAt = user.last_sign_in_at
      ? new Date(user.last_sign_in_at).getTime()
      : 0;
    const fifteenMinutes = 15 * 60 * 1000;

    if (!lastSignInAt || Date.now() - lastSignInAt > fifteenMinutes) {
      return jsonResponse({
        error: "Please sign in again before deleting your account.",
        code: "RECENT_AUTH_REQUIRED",
      }, 403);
    }

    // Explicit confirmation is required from the app.
    let body: { confirm?: boolean };
    try {
      body = await req.json();
    } catch {
      return jsonResponse({ error: "Confirmation is required." }, 400);
    }

    if (body?.confirm !== true) {
      return jsonResponse({
        error: "Please confirm account deletion.",
        code: "CONFIRMATION_REQUIRED",
      }, 400);
    }

    // Admin account ko student self-service endpoint se delete na hone dein.
    const { data: adminRecord, error: adminLookupError } = await adminClient
      .from("admin_users")
      .select("id")
      .eq("user_id", user.id)
      .maybeSingle();

    if (adminLookupError) {
      console.error("Admin lookup failed:", adminLookupError.message);
      return jsonResponse({ error: "Could not verify account type." }, 500);
    }

    if (adminRecord) {
      return jsonResponse({
        error: "Admin accounts cannot use student account deletion.",
      }, 403);
    }

    // Database cleanup ek hi PostgreSQL transaction mein hota hai.
    // Attempt answers + shared tests/questions ko delete nahi kiya jata.
    const { data: cleanupResult, error: cleanupError } = await adminClient
      .rpc("anonymize_student_account", { p_user_id: user.id });

    if (cleanupError) {
      console.error("Account anonymization failed:", cleanupError.message);
      return jsonResponse({
        error: "Account data could not be prepared for deletion. No Auth account deletion was performed.",
      }, 500);
    }

    // Auth user hamesha sabhi database cleanup ke baad delete hota hai.
    const { error: deleteError } = await adminClient.auth.admin.deleteUser(user.id);

    if (deleteError) {
      console.error("Auth deletion failed after anonymization:", deleteError.message);
      return jsonResponse({
        error: "Your test history has been anonymized, but final account deletion could not complete. Please contact support and retry.",
        code: "AUTH_DELETE_PENDING",
      }, 502);
    }

    return jsonResponse({
      success: true,
      cleanup: cleanupResult,
    });
  } catch (error) {
    console.error("Delete account function failed:", error);
    return jsonResponse({ error: "Unexpected server error." }, 500);
  }
});
