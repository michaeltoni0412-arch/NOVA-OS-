import { describe, it, expect } from "vitest";
import { openWindow, visibleWindows, apkStatus } from "./nova";
describe("NOVA execution boundaries", () => {
  it("does not impose an arbitrary two-instance restriction on web windows", () => {
    let windows = openWindow([], "notes", 1, 1);
    windows = openWindow(windows, "notes", 1, 2);
    windows = openWindow(windows, "notes", 1, 3);
    expect(visibleWindows(windows, 1)).toHaveLength(3);
    expect(new Set(windows.map((w) => w.id)).size).toBe(3);
  });
  it("never marks an imported APK as installed without a guest", () => {
    expect(apkStatus("Roblox.apk")).toBe("Not installed — Android guest runtime unavailable");
  });
  it("keeps minimized and other-workspace windows off the active desktop", () => {
    const windows = openWindow(openWindow([], "files", 1, 1), "notes", 2, 2);
    expect(visibleWindows(windows, 1).map((w) => w.id)).toEqual([1]);
    expect(
      visibleWindows(
        windows.map((w) => ({ ...w, minimized: true })),
        1,
      ),
    ).toHaveLength(0);
  });
});
