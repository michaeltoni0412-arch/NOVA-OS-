import { fireEvent, render, screen, cleanup } from "@testing-library/react";
import { afterEach, describe, expect, it } from "vitest";
import { Desktop } from "./desktop";
afterEach(cleanup);
describe("Session window preservation", () => {
  it("preserves note content when minimized and restored", () => {
    render(<Desktop />);
    fireEvent.click(screen.getByRole("button", { name: "Open Notes" }));
    fireEvent.change(screen.getByRole("textbox", { name: "Note" }), {
      target: { value: "Keep my work" },
    });
    fireEvent.click(screen.getByTitle("Minimize Notes"));
    expect(screen.queryByRole("textbox", { name: "Note" })).toBeNull();
    fireEvent.click(screen.getByRole("button", { name: "Open Notes" }));
    expect(screen.getByRole("textbox", { name: "Note" })).toHaveValue("Keep my work");
  });
});
