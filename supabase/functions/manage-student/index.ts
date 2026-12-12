
import { createClient } from "https://esm.sh/@supabase/supabase-js@2";

// Supabase से आवश्यक Environment Variables प्राप्त करें
const supabaseUrl = Deno.env.get("SUPABASE_URL")!;
const serviceRoleKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")!;

// CORS Settings - Admin Website से Request स्वीकार करने के लिए
const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers":
    "authorization, x-client-info, apikey, content-type",
  "Access-Control-Allow-Methods": "POST, OPTIONS",
};

// JSON Response भेजने का Helper Function
function jsonResponse(data: unknown, status = 200) {
  return new Response(JSON.stringify(data), {
    status,
    headers: {
      ...corsHeaders,
      "Content-Type": "application/json",
    },
  });
}

Deno.serve(async (req: Request) => {
  // Browser की CORS Preflight Request
  if (req.method === "OPTIONS") {
    return new Response("ok", { headers: corsHeaders });
  }

  try {
  if (req.method !== "POST") {
    return jsonResponse({ error: "Method not allowed" }, 405);
  }


    // Secure Admin Client बनाएँ
    // Service Role Key केवल Edge Function के Server पर रहेगी
    const adminClient = createClient(supabaseUrl, serviceRoleKey, {
      auth: {
        autoRefreshToken: false,
        persistSession: false,
      },
    });

    // Authorization Header से Student/Admin का JWT Token निकालें
    const authHeader = req.headers.get("Authorization");

    if (!authHeader) {
      return jsonResponse({ error: "Authorization required" }, 401);
    }

    const token = authHeader.replace(/^Bearer\s+/i, "").trim();

    if (!token) {
      return jsonResponse({ error: "Invalid login token" }, 401);
    }

    // Supabase Auth से JWT Token Verify करें
    const {
      data: { user },
      error: userError,
    } = await adminClient.auth.getUser(token);

    if (userError || !user) {
      console.error("User verification failed:", userError?.message);

      return jsonResponse({
        error: "Invalid login session",
      }, 401);
    }

    // Database से Admin का Active Status Verify करें
    const { data: adminRecord, error: adminError } = await adminClient
      .from("admin_users")
      .select("id, is_active")
      .eq("user_id", user.id)
      .eq("is_active", true)
      .maybeSingle();

    if (adminError || !adminRecord) {
      return jsonResponse({ error: "Active Admin access required" }, 403);
    }

    // Request Body पढ़ें
    const body = await req.json();

    const studentId = body.student_id as string;
    const action = body.action as string;
    const reason = (body.reason ?? "").toString().trim();

    // आवश्यक Inputs की Validation
    if (!studentId || !["block", "unblock"].includes(action)) {
      return jsonResponse({
        error: "Valid student_id and action are required",
      }, 400);
    }

    // Admin अपने ही Account को Student के रूप में Block नहीं कर सकता
    if (studentId === user.id) {
      return jsonResponse({
        error: "You cannot change your own account status",
      }, 400);
    }

    // Student Account मौजूद है या नहीं
    const { data: student, error: studentError } =
      await adminClient.auth.admin.getUserById(studentId);

    if (studentError || !student.user) {
      return jsonResponse({ error: "Student account not found" }, 404);
    }

    // किसी दूसरे Admin Account को Student समझकर Block न किया जा सके
    const { data: targetAdmin } = await adminClient
      .from("admin_users")
      .select("id")
      .eq("user_id", studentId)
      .maybeSingle();

    if (targetAdmin) {
      return jsonResponse({
        error: "Admin accounts cannot be blocked from Student Management",
      }, 403);
    }

    // Student का वर्तमान Status प्राप्त करें
    const { data: currentStatus, error: statusError } = await adminClient
      .from("student_account_status")
      .select("*")
      .eq("user_id", studentId)
      .maybeSingle();

    if (statusError) {
      throw statusError;
    }

    // पहले से मौजूद Status के आधार पर कार्रवाई की जाँच
    const isCurrentlyBlocked = currentStatus?.status === "blocked";

    if (action === "block" && isCurrentlyBlocked) {
      return jsonResponse({ error: "Student is already blocked" }, 409);
    }

    if (action === "unblock" && !isCurrentlyBlocked) {
      return jsonResponse({ error: "Student is not blocked" }, 409);
    }

    const newStatus = action === "block" ? "blocked" : "active";

    // Database में Student का नया Status Save करें
    const { error: updateError } = await adminClient
      .from("student_account_status")
      .upsert({
        user_id: studentId,
        status: newStatus,
        block_reason: action === "block" ? reason : null,
        blocked_at: action === "block" ? new Date().toISOString() : null,
        blocked_by: action === "block" ? user.id : null,
        updated_at: new Date().toISOString(),
      });

    if (updateError) {
      throw updateError;
    }

    // Block होने पर Supabase Auth User को Ban करें
    // Unblock होने पर Ban हटाएँ
    const { error: authUpdateError } =
      await adminClient.auth.admin.updateUserById(studentId, {
        ban_duration: action === "block" ? "876000h" : "none",
      });

    if (authUpdateError) {
      // Auth Update असफल होने पर पुराना Database Status Restore करें
      if (currentStatus) {
        await adminClient
          .from("student_account_status")
          .upsert(currentStatus);
      } else {
        await adminClient
          .from("student_account_status")
          .delete()
          .eq("user_id", studentId);
      }

      throw authUpdateError;
    }

    // हर Block/Unblock Action की History Save करें
    const { error: historyError } = await adminClient
      .from("student_account_history")
      .insert({
        student_id: studentId,
        action: action === "block" ? "blocked" : "unblocked",
        reason: reason || null,
        performed_by: user.id,
      });

    if (historyError) {
      console.error("History insert failed:", historyError.message);
    }

    return jsonResponse({
      success: true,
      message: action === "block"
        ? "Student account blocked successfully"
        : "Student account unblocked successfully",
      student_id: studentId,
      status: newStatus,
    });

  } catch (error) {
    console.error("Manage Student Error:", error);

    return jsonResponse({
      error: error instanceof Error ? error.message : "Internal server error",
    }, 500);
  }
});
