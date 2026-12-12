// TestKosh - Firebase Push Notification Edge Function
// यह Function केवल Server पर चलेगा। Firebase Private Key App में नहीं जाएगी।

import { createClient } from "https://esm.sh/@supabase/supabase-js@2";

// Browser/Admin Website से आने वाली Request के लिए CORS Settings
const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers":
    "authorization, x-client-info, apikey, content-type, x-testkosh-cron-secret",
  "Access-Control-Allow-Methods": "POST, OPTIONS",
};

// Base64 URL Encoding Helper
function base64UrlEncode(value: Uint8Array | string): string {
  const bytes =
    typeof value === "string"
      ? new TextEncoder().encode(value)
      : value;

  let binary = "";
  bytes.forEach((byte) => {
    binary += String.fromCharCode(byte);
  });

  return btoa(binary)
    .replace(/\+/g, "-")
    .replace(/\//g, "_")
    .replace(/=+$/g, "");
}

// PEM Private Key को Crypto Key में बदलें
function pemToArrayBuffer(pem: string): ArrayBuffer {
  const base64 = pem
    .replace(/-----BEGIN PRIVATE KEY-----/g, "")
    .replace(/-----END PRIVATE KEY-----/g, "")
    .replace(/\s/g, "");

  const binary = atob(base64);
  const bytes = new Uint8Array(binary.length);

  for (let i = 0; i < binary.length; i++) {
    bytes[i] = binary.charCodeAt(i);
  }

  return bytes.buffer;
}

// Firebase Service Account से OAuth Access Token प्राप्त करें
async function getFirebaseAccessToken(serviceAccount: {
  client_email: string;
  private_key: string;
  token_uri: string;
}) {
  const now = Math.floor(Date.now() / 1000);

  const jwtHeader = base64UrlEncode(
    JSON.stringify({
      alg: "RS256",
      typ: "JWT",
    }),
  );

  const jwtPayload = base64UrlEncode(
    JSON.stringify({
      iss: serviceAccount.client_email,
      scope: "https://www.googleapis.com/auth/firebase.messaging",
      aud: serviceAccount.token_uri,
      iat: now,
      exp: now + 3600,
    }),
  );

  const unsignedToken = `${jwtHeader}.${jwtPayload}`;

  // Private Key से JWT Sign करें
  const privateKey = await crypto.subtle.importKey(
    "pkcs8",
    pemToArrayBuffer(serviceAccount.private_key),
    {
      name: "RSASSA-PKCS1-v1_5",
      hash: "SHA-256",
    },
    false,
    ["sign"],
  );

  const signature = await crypto.subtle.sign(
    "RSASSA-PKCS1-v1_5",
    privateKey,
    new TextEncoder().encode(unsignedToken),
  );

  const signedJwt =
    `${unsignedToken}.${base64UrlEncode(new Uint8Array(signature))}`;

  // Google OAuth से Access Token लें
  const tokenResponse = await fetch(serviceAccount.token_uri, {
    method: "POST",
    headers: {
      "Content-Type": "application/x-www-form-urlencoded",
    },
    body: new URLSearchParams({
      grant_type: "urn:ietf:params:oauth:grant-type:jwt-bearer",
      assertion: signedJwt,
    }),
  });

  const tokenData = await tokenResponse.json();

  if (!tokenResponse.ok) {
    throw new Error(
      `Firebase OAuth Error: ${JSON.stringify(tokenData)}`,
    );
  }

  return tokenData.access_token as string;
}

// एक Device पर Firebase Push Notification भेजें
async function sendFcmMessage(
  accessToken: string,
  projectId: string,
  deviceToken: string,
  title: string,
  body: string,
  announcementId: string,
) {
  const response = await fetch(
    `https://fcm.googleapis.com/v1/projects/${projectId}/messages:send`,
    {
      method: "POST",
      headers: {
        "Authorization": `Bearer ${accessToken}`,
        "Content-Type": "application/json",
      },
      body: JSON.stringify({
        message: {
          token: deviceToken,
          notification: {
            title,
            body,
          },
          data: {
            type: "announcement",
            announcement_id: announcementId,
          },
          android: {
            priority: "high",
            notification: {
              channel_id: "testkosh_announcements",
              sound: "default",
            },
          },
        },
      }),
    },
  );

  const result = await response.json();

  return {
    success: response.ok,
    invalidToken:
      result?.error?.details?.some(
        (item: { errorCode?: string }) =>
          item.errorCode === "UNREGISTERED",
      ) ?? false,
    error: response.ok ? null : result,
  };
}

// Edge Function का मुख्य Handler
Deno.serve(async (req: Request) => {
  if (req.method === "OPTIONS") {
    return new Response("ok", { headers: corsHeaders });
  }

  if (req.method !== "POST") {
    return new Response(
      JSON.stringify({ error: "केवल POST Request स्वीकार है।" }),
      {
        status: 405,
        headers: {
          ...corsHeaders,
          "Content-Type": "application/json",
        },
      },
    );
  }

  let currentStage = "request_start";

  try {
    currentStage = "load_secrets";
    // Supabase Environment Variables
    const supabaseUrl = Deno.env.get("SUPABASE_URL");
    const serviceRoleKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY");
    const firebaseJson = Deno.env.get("FIREBASE_SERVICE_ACCOUNT");

    if (!supabaseUrl || !serviceRoleKey || !firebaseJson) {
      throw new Error("Supabase या Firebase Secret उपलब्ध नहीं है।");
    }

    currentStage = "parse_firebase_service_account";
    // Firebase Service Account JSON पढ़ें
    const serviceAccount = JSON.parse(firebaseJson);

    if (
      !serviceAccount.project_id ||
      !serviceAccount.client_email ||
      !serviceAccount.private_key ||
      !serviceAccount.token_uri
    ) {
      throw new Error("Firebase Service Account JSON अधूरा है।");
    }

        currentStage = "create_supabase_client";
    // Server-side Supabase Client
    const supabase = createClient(supabaseUrl, serviceRoleKey, {
      auth: {
        autoRefreshToken: false,
        persistSession: false,
      },
    });

    currentStage = "authenticate_admin_or_cron";
    // Cron Secret और Admin JWT दोनों में से एक Authentication जरूरी है
    const configuredCronSecret = Deno.env.get("TESTKOSH_CRON_SECRET");
    const receivedCronSecret = req.headers.get("x-testkosh-cron-secret");

    const isCronRequest =
      !!configuredCronSecret &&
      !!receivedCronSecret &&
      receivedCronSecret === configuredCronSecret;

    if (!isCronRequest) {
      // Cron Secret सही नहीं है तो Admin Login Token Verify करें
      const authHeader = req.headers.get("Authorization");

      if (!authHeader?.startsWith("Bearer ")) {
        return new Response(
          JSON.stringify({ error: "Login आवश्यक है।" }),
          {
            status: 401,
            headers: {
              ...corsHeaders,
              "Content-Type": "application/json",
            },
          },
        );
      }

      const userJwt = authHeader.replace("Bearer ", "");

      // Login Token से User की पहचान करें
      const { data: userData, error: userError } =
        await supabase.auth.getUser(userJwt);

      if (userError || !userData.user) {
        return new Response(
          JSON.stringify({ error: "Invalid Login Session." }),
          {
            status: 401,
            headers: {
              ...corsHeaders,
              "Content-Type": "application/json",
            },
          },
        );
      }

      // केवल Active Admin को Manual Push की अनुमति
      const { data: admin, error: adminError } = await supabase
        .from("admin_users")
        .select("user_id, is_active")
        .eq("user_id", userData.user.id)
        .eq("is_active", true)
        .maybeSingle();

      if (adminError) {
        console.error("Admin Permission Query Error:", adminError);

        return new Response(
          JSON.stringify({
            error: "Admin Permission जाँचने में Database Error हुई।",
            details: adminError.message,
          }),
          {
            status: 500,
            headers: {
              ...corsHeaders,
              "Content-Type": "application/json",
            },
          },
        );
      }

      if (!admin) {
        return new Response(
          JSON.stringify({
            error: "आपको Admin Permission नहीं है।",
          }),
          {
            status: 403,
            headers: {
              ...corsHeaders,
              "Content-Type": "application/json",
            },
          },
        );
      }
    }

    console.log(
      "Push Request Authenticated:",
      isCronRequest ? "CRON" : "ADMIN",
    );

    currentStage = "parse_announcement_request";
    // Request से Announcement ID प्राप्त करें
    const requestData = await req.json();
    const announcementId = requestData.announcement_id;

    if (
      typeof announcementId !== "string" ||
      !/^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i
        .test(announcementId)
    ) {
      return new Response(
        JSON.stringify({ error: "Valid Announcement ID आवश्यक है।" }),
        {
          status: 400,
          headers: {
            ...corsHeaders,
            "Content-Type": "application/json",
          },
        },
      );
    }

    // Database Lookup से पहले प्राप्त ID Log करें
    console.log("Received Announcement ID:", announcementId);

    currentStage = "lookup_announcement";
    // Database से Announcement प्राप्त करें
    const { data: announcement, error: announcementError } =
      await supabase
        .from("announcements")
        .select(
          "id, title_hi, title_en, body_hi, body_en, audience_type, status, scheduled_at, expires_at",
        )
        .eq("id", announcementId)
        .maybeSingle();

    // Database Query में वास्तविक Error जाँचें
    if (announcementError) {
      console.error("Announcement Lookup Database Error:", announcementError);

      return new Response(
        JSON.stringify({
          error: "Announcement Database Lookup Failed",
          details: announcementError.message,
          code: announcementError.code,
        }),
        {
          status: 500,
          headers: {
            ...corsHeaders,
            "Content-Type": "application/json",
          },
        },
      );
    }

    // यदि इस ID का कोई Record नहीं मिला
    if (!announcement) {
      console.error("Announcement Record Not Found:", announcementId);

      return new Response(
        JSON.stringify({
          error: "Announcement नहीं मिला।",
          announcement_id: announcementId,
        }),
        {
          status: 404,
          headers: {
            ...corsHeaders,
            "Content-Type": "application/json",
          },
        },
      );
    }

    // मिला हुआ Record Log करें (Private Content Log नहीं करेंगे)
    console.log("Announcement Found:", {
      id: announcement.id,
      status: announcement.status,
      audience_type: announcement.audience_type,
    });

    // केवल वर्तमान में Published Announcement भेजें
    const now = Date.now();

    if (
      announcement.status !== "published" ||
      (announcement.scheduled_at &&
        new Date(announcement.scheduled_at).getTime() > now) ||
      (announcement.expires_at &&
        new Date(announcement.expires_at).getTime() <= now)
    ) {
      return new Response(
        JSON.stringify({
          error: "यह Announcement अभी भेजने योग्य Published स्थिति में नहीं है।",
        }),
        {
          status: 400,
          headers: {
            ...corsHeaders,
            "Content-Type": "application/json",
          },
        },
      );
    }

    currentStage = "claim_push";
    // हर Announcement के लिए Push केवल एक बार शुरू करने की अनुमति
    const { data: pushClaimed, error: claimError } = await supabase.rpc(
      "claim_announcement_push",
      {
        p_announcement_id: announcementId,
      },
    );

    if (claimError) {
      console.error("Push Claim Error:", claimError);

      throw new Error(
        "Announcement Push Claim नहीं हो सका: " + claimError.message,
      );
    }

    // यदि पहले ही Push शुरू या पूरा हो चुका है तो दोबारा न भेजें
    if (!pushClaimed) {
      return new Response(
        JSON.stringify({
          success: true,
          skipped: true,
          message: "इस Announcement की Push पहले ही शुरू या पूरी हो चुकी है।",
          announcement_id: announcementId,
        }),
        {
          headers: {
            ...corsHeaders,
            "Content-Type": "application/json",
          },
        },
      );
    }

    currentStage = "load_target_devices";
    // Target Students की Device List प्राप्त करें
    let deviceQuery = supabase
      .from("student_devices")
      .select("id, user_id, fcm_token");

    // वर्तमान Admin Notifications UI केवल सभी Students को Target करता है।
    // भविष्य में Exam-wise Audience जोड़ने पर उसकी Database Schema और Query अलग से जोड़ें।
    if (announcement.audience_type !== "all") {
      throw new Error("यह Announcement Audience Type अभी समर्थित नहीं है।");
    }

    const { data: devices, error: devicesError } = await deviceQuery;

    if (devicesError) {
      throw new Error("Student Devices प्राप्त नहीं हुए।");
    }

    // बिना Device Token वाले Students को छोड़ें
    const validDevices = (devices ?? []).filter(
      (device) => device.fcm_token,
    );

    if (validDevices.length === 0) {
      currentStage = "save_no_device_result";

      // Token उपलब्ध न होने पर भी Push Log पूरा करें, ताकि Claim processing में अटका न रहे।
      const { error: noDeviceLogError } = await supabase
        .from("announcement_push_logs")
        .update({
          status: "failed",
          total_devices: devices?.length ?? 0,
          sent_count: 0,
          failed_count: 0,
          completed_at: new Date().toISOString(),
          updated_at: new Date().toISOString(),
          last_error: "कोई Registered FCM Device Token नहीं मिला।",
        })
        .eq("announcement_id", announcementId);

      if (noDeviceLogError) {
        throw new Error(
          "No-device Push Log Save नहीं हुआ: " + noDeviceLogError.message,
        );
      }

      return new Response(
        JSON.stringify({
          success: false,
          announcement_id: announcementId,
          message: "कोई Registered FCM Device Token नहीं मिला।",
          total_devices: devices?.length ?? 0,
          sent: 0,
          failed: 0,
          status: "failed",
        }),
        {
          headers: {
            ...corsHeaders,
            "Content-Type": "application/json",
          },
        },
      );
    }

    currentStage = "firebase_oauth";
    // Firebase OAuth Access Token प्राप्त करें
    const accessToken = await getFirebaseAccessToken(serviceAccount);

    let sent = 0;
    let failed = 0;
    const invalidDeviceIds: string[] = [];

    currentStage = "send_fcm_messages";
    // सभी लक्षित Devices पर Notification भेजें
    for (const device of validDevices) {
      const result = await sendFcmMessage(
        accessToken,
        serviceAccount.project_id,
        device.fcm_token,
        announcement.title_hi || announcement.title_en || "TestKosh",
        announcement.body_hi || announcement.body_en || "नई सूचना उपलब्ध है।",
        announcement.id,
      );

      if (result.success) {
        sent++;
      } else {
        failed++;

        if (result.invalidToken) {
          invalidDeviceIds.push(device.id);
        }

        // Error Details Server Log में रहेंगी
        console.error("FCM Send Error:", result.error);
      }
    }

    currentStage = "cleanup_invalid_tokens";
    // Firebase द्वारा Invalid बताए गए Tokens हटाएँ
    if (invalidDeviceIds.length > 0) {
      const { error: deleteError } = await supabase
        .from("student_devices")
        .delete()
        .in("id", invalidDeviceIds);

      if (deleteError) {
        console.error("Invalid Token Cleanup Error:", deleteError);
      }
    }

    // Push का अंतिम Status निर्धारित करें
    const finalStatus =
      failed === 0
        ? "sent"
        : sent === 0
          ? "failed"
          : "partial";

    currentStage = "save_push_result";
    // Push का Result Database में Save करें
    const { error: logError } = await supabase
      .from("announcement_push_logs")
      .update({
        status: finalStatus,
        total_devices: validDevices.length,
        sent_count: sent,
        failed_count: failed,
        completed_at: new Date().toISOString(),
        updated_at: new Date().toISOString(),
        last_error:
          failed > 0
            ? `${failed} Device पर Push भेजने में समस्या हुई।`
            : null,
      })
      .eq("announcement_id", announcementId);

    if (logError) {
      console.error("Push Log Update Error:", logError);
    }

    return new Response(
      JSON.stringify({
        success: failed === 0,
        announcement_id: announcementId,
        total_devices: validDevices.length,
        sent,
        failed,
        status: finalStatus,
        invalid_tokens_removed: invalidDeviceIds.length,
      }),
      {
        headers: {
          ...corsHeaders,
          "Content-Type": "application/json",
        },
      },
    );
  } catch (error) {
    const errorMessage = error instanceof Error
      ? error.message
      : "Push Notification भेजने में समस्या हुई।";
    const errorStack = error instanceof Error ? error.stack : undefined;

    // अगली जाँच में पता चले कि Function किस चरण पर रुका था।
    console.error("Push Notification Function Error:", {
      stage: currentStage,
      message: errorMessage,
      stack: errorStack,
    });

    return new Response(
      JSON.stringify({
        error: errorMessage,
        stage: currentStage,
      }),
      {
        status: 500,
        headers: {
          ...corsHeaders,
          "Content-Type": "application/json",
        },
      },
    );
  }
});