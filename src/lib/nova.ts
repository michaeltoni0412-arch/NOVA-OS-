import {
  Folder,
  Globe,
  Settings,
  StickyNote,
  Calculator,
  Image,
  Terminal,
  Activity,
  Boxes,
  Sparkles,
} from "lucide-react";
export const apps = [
  { id: "files", name: "Files", icon: Folder, tone: "blue", category: "Essentials" },
  { id: "browser", name: "Browser", icon: Globe, tone: "mint", category: "Essentials" },
  { id: "notes", name: "Notes", icon: StickyNote, tone: "yellow", category: "Productivity" },
  {
    id: "calculator",
    name: "Calculator",
    icon: Calculator,
    tone: "coral",
    category: "Productivity",
  },
  { id: "gallery", name: "Gallery", icon: Image, tone: "pink", category: "Essentials" },
  { id: "terminal", name: "Terminal", icon: Terminal, tone: "neutral", category: "System" },
  { id: "monitor", name: "System monitor", icon: Activity, tone: "mint", category: "System" },
  { id: "manager", name: "App manager", icon: Boxes, tone: "blue", category: "System" },
  { id: "settings", name: "Settings", icon: Settings, tone: "neutral", category: "System" },
  { id: "assistant", name: "NOVA AI", icon: Sparkles, tone: "mint", category: "Essentials" },
] as const;
export type AppId = (typeof apps)[number]["id"];
export type NovaWindow = {
  id: number;
  app: AppId;
  minimized: boolean;
  maximized: boolean;
  workspace: number;
  x: number;
  y: number;
};
export function openWindow(
  windows: NovaWindow[],
  app: AppId,
  workspace: number,
  id: number,
): NovaWindow[] {
  return [...windows, { id, app, workspace, minimized: false, maximized: false, x: 0, y: 0 }];
}
export function visibleWindows(windows: NovaWindow[], workspace: number) {
  return windows.filter((w) => w.workspace === workspace && !w.minimized);
}
export function apkStatus(_filename: string) {
  return "Not installed — Android guest runtime unavailable";
}
