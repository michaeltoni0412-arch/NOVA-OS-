import { createFileRoute } from "@tanstack/react-router";
import { Desktop } from "@/components/nova/desktop";
export const Route = createFileRoute("/")({
  head: () => ({
    meta: [
      { title: "NOVA OS — Your personal workspace" },
      {
        name: "description",
        content:
          "Explore NOVA OS: a touch-friendly web desktop with multiple workspaces, windowed applications, files and notes.",
      },
      { property: "og:title", content: "NOVA OS — Your personal workspace" },
      {
        property: "og:description",
        content: "A personal web desktop for your ideas, files and everyday essentials.",
      },
      { property: "og:type", content: "website" },
      { name: "twitter:card", content: "summary_large_image" },
    ],
  }),
  component: Desktop,
});
