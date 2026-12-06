import "@testing-library/jest-dom/vitest";
import { cleanup } from "@testing-library/react";
import { afterAll, afterEach, beforeAll, beforeEach, vi } from "vitest";

import { clearAuthToken } from "@/api/core/authToken";
import { createMockHandlers } from "@/api/mocks/handlers";
import { server } from "@/api/mocks/node";

/** 音は jsdom では鳴らせないので、呼ばれたかだけを見る（テストでは `vi.mocked(playSe)` で確かめる） */
vi.mock("@/shared/sound/sound", () => ({ SE_KEYS: [], playSe: vi.fn(), playBgm: vi.fn(), preloadSes: vi.fn() }));

beforeAll(() => {
  server.listen({ onUnhandledRequest: "error" });
});

beforeEach(() => {
  server.resetHandlers(...createMockHandlers());
});

afterEach(() => {
  cleanup();
  vi.clearAllMocks();
  clearAuthToken();
});

afterAll(() => {
  server.close();
});
