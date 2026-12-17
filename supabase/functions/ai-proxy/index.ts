// Deploy this Supabase Edge Function so NO AI API keys ever exist inside the Android APK:
//   1. supabase secrets set GROQ_API_KEY=... GEMINI_API_KEY=... OPENROUTER_API_KEY=...
//   2. supabase functions deploy ai-proxy
//   3. Remove client-side AI keys from your app Secrets panel.

import { serve } from "https://deno.land/std@0.224.0/http/server.ts";

interface ProxyRequest {
  prompt: string;
  systemInstruction?: string;
  imageBase64?: string;
  imageMimeType?: string;
  expectStructuredJson?: boolean;
  maxTokens?: number;
  preferredProvider?: "groq" | "gemini" | "cloudflare" | "openrouter";
}

const CORS_HEADERS = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type",
};

serve(async (req: Request) => {
  if (req.method === "OPTIONS") {
    return new Response("ok", { headers: CORS_HEADERS });
  }

  try {
    const body = (await req.json()) as ProxyRequest;
    const prompt = (body.prompt ?? "").trim();
    if (!prompt && !body.imageBase64) {
      return jsonResponse({ error: "Empty request" }, 400);
    }

    const baseOrder: Array<"groq" | "gemini" | "cloudflare" | "openrouter"> = [
      "groq",
      "gemini",
      "cloudflare",
      "openrouter",
    ];
    const order = body.preferredProvider
      ? [body.preferredProvider, ...baseOrder.filter((p) => p !== body.preferredProvider)]
      : baseOrder;

    for (const provider of order) {
      try {
        if (provider === "gemini") {
          const key = Deno.env.get("GEMINI_API_KEY")?.trim();
          if (!key) continue;
          const text = await callGemini(key, body);
          return jsonResponse({ text, provider: "proxy", model: "protected" }, 200);
        }
        if (provider === "groq") {
          const key = Deno.env.get("GROQ_API_KEY")?.trim();
          if (!key) continue;
          const text = await callGroq(key, body);
          return jsonResponse({ text, provider: "proxy", model: "protected" }, 200);
        }
        if (provider === "openrouter") {
          const key = Deno.env.get("OPENROUTER_API_KEY")?.trim();
          if (!key) continue;
          const text = await callOpenAICompat(
            "https://openrouter.ai/api/v1/chat/completions",
            key,
            "openrouter/auto",
            body,
          );
          return jsonResponse({ text, provider: "proxy", model: "protected" }, 200);
        }
        if (provider === "cloudflare") {
          const token = Deno.env.get("CLOUDFLARE_API_TOKEN")?.trim();
          const accountId = Deno.env.get("CLOUDFLARE_ACCOUNT_ID")?.trim();
          if (!token || !accountId) continue;
          const model = body.imageBase64
            ? "@cf/meta/llama-3.2-11b-vision-instruct"
            : "@cf/meta/llama-3.1-8b-instruct-fast";
          const text = await callCloudflare(accountId, token, model, body);
          return jsonResponse({ text, provider: "proxy", model: "protected" }, 200);
        }
      } catch (_err) {
        // Fail over silently to the next server-side provider
      }
    }

    return jsonResponse({ error: "No server-side AI provider available" }, 502);
  } catch (_err) {
    return jsonResponse({ error: "Invalid request" }, 400);
  }
});

async function callGroq(key: string, body: ProxyRequest): Promise<string> {
  const model = body.imageBase64 ? "qwen/qwen3.8-27b" : "openai/gpt-oss-120b";
  return await callOpenAICompat(
    "https://api.groq.com/openai/v1/chat/completions",
    key,
    model,
    body,
    true,
  );
}

async function callOpenAICompat(
  endpoint: string,
  apiKey: string,
  model: string,
  body: ProxyRequest,
  isGroq = false,
): Promise<string> {
  const messages: Array<Record<string, unknown>> = [];
  if (body.systemInstruction) {
    messages.push({ role: "system", content: body.systemInstruction });
  }
  const userContent = body.imageBase64
    ? [
        { type: "text", text: body.prompt },
        {
          type: "image_url",
          image_url: {
            url: `data:${body.imageMimeType ?? "image/jpeg"};base64,${body.imageBase64}`,
          },
        },
      ]
    : body.prompt;
  messages.push({ role: "user", content: userContent });

  const payload: Record<string, unknown> = {
    model,
    messages,
    temperature: 0.15,
    max_tokens: isGroq ? Math.max(body.maxTokens ?? 900, 768) : (body.maxTokens ?? 900),
  };
  if (isGroq) {
    payload.reasoning_effort = "low";
  }
  if (body.expectStructuredJson && !body.imageBase64) {
    payload.response_format = { type: "json_object" };
  }

  const resp = await fetch(endpoint, {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
      Authorization: `Bearer ${apiKey}`,
    },
    body: JSON.stringify(payload),
  });
  if (!resp.ok) throw new Error(`HTTP ${resp.status}`);
  const data = await resp.json();
  const text = data?.choices?.[0]?.message?.content?.trim();
  if (!text) throw new Error("Empty response");
  return text;
}

async function callGemini(apiKey: string, body: ProxyRequest): Promise<string> {
  const parts: Array<Record<string, unknown>> = [{ text: body.prompt }];
  if (body.imageBase64) {
    parts.push({
      inlineData: {
        mimeType: body.imageMimeType ?? "image/jpeg",
        data: body.imageBase64,
      },
    });
  }
  const generationConfig: Record<string, unknown> = {
    temperature: 0.15,
    maxOutputTokens: body.maxTokens ?? 900,
  };
  if (body.expectStructuredJson) {
    generationConfig.responseMimeType = "application/json";
  }
  const payload: Record<string, unknown> = {
    contents: [{ role: "user", parts }],
    generationConfig,
  };
  if (body.systemInstruction) {
    payload.systemInstruction = { parts: [{ text: body.systemInstruction }] };
  }

  const resp = await fetch(
    "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent",
    {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        "x-goog-api-key": apiKey,
      },
      body: JSON.stringify(payload),
    },
  );
  if (!resp.ok) throw new Error(`HTTP ${resp.status}`);
  const data = await resp.json();
  const respParts = data?.candidates?.[0]?.content?.parts ?? [];
  const text = respParts
    .map((p: { text?: string }) => p.text ?? "")
    .join("\n")
    .trim();
  if (!text) throw new Error("Empty response");
  return text;
}

async function callCloudflare(
  accountId: string,
  token: string,
  model: string,
  body: ProxyRequest,
): Promise<string> {
  const messages: Array<Record<string, unknown>> = [];
  if (body.systemInstruction) {
    messages.push({ role: "system", content: body.systemInstruction });
  }
  messages.push({ role: "user", content: body.prompt });
  const resp = await fetch(
    `https://api.cloudflare.com/client/v4/accounts/${accountId}/ai/run/${model}`,
    {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        Authorization: `Bearer ${token}`,
      },
      body: JSON.stringify({ messages, max_tokens: body.maxTokens ?? 900 }),
    },
  );
  if (!resp.ok) throw new Error(`HTTP ${resp.status}`);
  const data = await resp.json();
  const text =
    data?.result?.response?.trim() ??
    data?.result?.choices?.[0]?.message?.content?.trim();
  if (!text) throw new Error("Empty response");
  return text;
}

function jsonResponse(payload: unknown, status: number): Response {
  return new Response(JSON.stringify(payload), {
    status,
    headers: {
      ...CORS_HEADERS,
      "Content-Type": "application/json",
    },
  });
}
