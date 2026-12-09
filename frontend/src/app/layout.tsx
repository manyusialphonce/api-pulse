import type { Metadata } from "next"; import type { ReactNode } from "react"; import "./globals.css";
export const metadata: Metadata = { title: "API PULSE — Uptime Intelligence", description: "Monitor APIs, track uptime, and investigate incidents." };
export default function RootLayout({children}:{children:ReactNode}) { return <html lang="en"><body>{children}</body></html>; }
