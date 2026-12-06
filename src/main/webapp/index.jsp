<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ page import="com.fraudguard.util.AppConfig" %>
<%@ page import="com.fraudguard.util.SecurityUtil" %>
<%
    request.setAttribute("pageTitle", "Autonomous Financial Integrity");
    String cp = request.getContextPath();
    boolean isDemoInstance = AppConfig.isDemoMode();
    String demoSiteUrl = SecurityUtil.sanitize(AppConfig.getDemoSiteUrl());
    String mainSiteUrl = SecurityUtil.sanitize(AppConfig.getMainSiteUrl());
    com.fraudguard.model.User currentUser = (com.fraudguard.model.User) session.getAttribute("currentUser");
    String dashLink = cp + "/login";
    String btnText = "Sign In / Access System";
    if (currentUser != null) {
        if (currentUser.isAdmin() || currentUser.isAnalyst()) {
            dashLink = cp + "/admin/dashboard";
        } else {
            dashLink = cp + "/dashboard";
        }
        btnText = "Go to Dashboard";
    }
%>
<jsp:include page="/views/common/header.jsp" />

<style>
    /* Landing Page Specific Styles */
    .landing-wrapper {
        width: 100%;
        background-color: var(--bg-primary);
        color: var(--text-primary);
        font-family: 'Inter', sans-serif;
    }

    /* Hero Section */
    .hero-section {
        position: relative;
        display: flex;
        flex-direction: column;
        align-items: center;
        justify-content: center;
        text-align: center;
        padding: 2rem 2rem 0;
        z-index: 1;
    }
    .hero-glow {
        position: absolute;
        top: 0;
        left: 0;
        transform: translate3d(50vw, 35vh, 0) translate(-50%, -50%);
        width: 720px;
        height: 720px;
        background: radial-gradient(circle, rgba(234, 88, 12, 0.14) 0%, rgba(56, 189, 248, 0.06) 38%, transparent 68%);
        z-index: -1;
        will-change: transform;
        pointer-events: none;
    }
    .hero-title {
        font-size: clamp(2.5rem, 6vw, 4.5rem);
        font-weight: 800;
        letter-spacing: -0.03em;
        line-height: 1.1;
        margin-bottom: 1.5rem;
        color: var(--text-primary);
        text-shadow: 0 4px 24px rgba(234, 88, 12, 0.15);
        opacity: 1;
        transform: none; /* Let JS handle reveal */
    }
    .hero-title span {
        background: linear-gradient(135deg, var(--primary, #ea580c), #f43f5e);
        -webkit-background-clip: text;
        -webkit-text-fill-color: transparent;
        display: inline-block;
        opacity: 0; /* Hidden until JS types it out */
    }
    .hero-subtitle {
        font-size: clamp(1rem, 2vw, 1.25rem);
        color: var(--text-secondary);
        max-width: 600px;
        margin-bottom: 2rem;
        line-height: 1.6;
        animation: fade-up 0.55s cubic-bezier(0.2, 0.8, 0.2, 1) 0.12s forwards;
        opacity: 0;
        transform: translateY(20px);
    }
    @keyframes fade-up {
        to { opacity: 1; transform: translateY(0); }
    }
    .hero-cta {
        position: relative;
        padding: 1rem 2.5rem;
        font-size: 1.1rem;
        font-weight: 600;
        border-radius: 50px;
        color: #fff;
        text-decoration: none;
        transition: all 0.4s cubic-bezier(0.2, 0.8, 0.2, 1);
        box-shadow: 0 4px 20px rgba(234, 88, 12, 0.3);
        animation: fade-up 0.55s cubic-bezier(0.2, 0.8, 0.2, 1) 0.2s forwards;
        opacity: 0;
        transform: translateY(20px);
        background: var(--bg-primary); /* Base color behind text */
        z-index: 1;
        overflow: hidden;
    }
    .hero-cta::before {
        content: '';
        position: absolute;
        inset: -2px;
        z-index: -2;
        background: conic-gradient(from 0deg, var(--primary, #ea580c), #f43f5e, #38bdf8, var(--primary, #ea580c));
        animation: spin-gradient 4s linear infinite;
    }
    .hero-cta::after {
        content: '';
        position: absolute;
        inset: 2px;
        background: var(--primary, #ea580c);
        border-radius: 50px;
        z-index: -1;
        transition: background 0.3s;
    }
    .hero-cta:hover::after {
        background: #f97316;
    }
    .hero-cta:hover {
        transform: translateY(-4px) scale(1.05);
        box-shadow: 0 8px 30px rgba(234, 88, 12, 0.5);
    }
    .hero-cta-secondary {
        display: inline-flex;
        align-items: center;
        justify-content: center;
        gap: 0.45rem;
        padding: 0.9rem 1.75rem;
        font-size: 1rem;
        font-weight: 600;
        border-radius: 50px;
        color: var(--text-primary);
        text-decoration: none;
        transition: all 0.4s cubic-bezier(0.2, 0.8, 0.2, 1);
        border: 1px solid rgba(56, 189, 248, 0.35);
        background: rgba(15, 23, 42, 0.55);
        backdrop-filter: blur(10px);
        box-shadow: inset 0 0 10px rgba(56, 189, 248, 0.1), 0 0 15px rgba(56, 189, 248, 0.14);
        animation: fade-up 0.55s cubic-bezier(0.2, 0.8, 0.2, 1) 0.26s forwards;
        opacity: 0;
        transform: translateY(20px);
    }
    .hero-cta-secondary svg {
        width: 16px;
        height: 16px;
        flex-shrink: 0;
    }
    [data-theme="light"] .hero-cta-secondary {
        background: rgba(255, 255, 255, 0.9);
        color: #0f172a;
        border-color: rgba(15, 23, 42, 0.16);
        box-shadow: 0 2px 10px rgba(15, 23, 42, 0.06);
    }
    .hero-cta-secondary:hover {
        background: rgba(15, 23, 42, 0.85);
        border-color: #38bdf8;
        transform: translateY(-4px) scale(1.03);
        box-shadow: inset 0 0 20px rgba(56, 189, 248, 0.2), 0 8px 30px rgba(56, 189, 248, 0.35);
        color: #38bdf8;
    }
    [data-theme="light"] .hero-cta-secondary:hover {
        background: #ffffff;
        color: #0284c7;
        border-color: #0284c7;
        box-shadow: 0 6px 20px rgba(2, 132, 199, 0.18);
    }
    @keyframes spin-gradient {
        100% { transform: rotate(360deg); }
    }

    /* Animation Pipeline & 3D Glass Tilt */
    .pipeline-wrapper {
        perspective: 1200px;
        width: 100%;
        max-width: 900px;
        margin: 2rem auto 4rem;
        animation: fade-up 0.6s cubic-bezier(0.2, 0.8, 0.2, 1) 0.32s forwards;
        opacity: 0;
        transform: translateY(20px);
    }
    .pipeline-container {
        position: relative;
        width: 100%;
        height: 320px;
        border-radius: 24px;
        background: rgba(30, 41, 59, 0.3);
        border: 1px solid var(--border-color);
        backdrop-filter: blur(16px);
        -webkit-backdrop-filter: blur(16px);
        display: flex;
        align-items: center;
        justify-content: center;
        overflow: hidden;
        box-shadow: inset 0 0 40px rgba(0,0,0,0.1), 0 20px 50px rgba(0,0,0,0.15);
        transform-style: preserve-3d;
        transition: transform 0.1s ease-out; /* JS handles dynamic tilt */
    }
    .pipeline-glare {
        position: absolute;
        top: 0; left: 0; right: 0; bottom: 0;
        background: radial-gradient(circle at 50% 50%, rgba(255,255,255,0.1) 0%, transparent 50%);
        opacity: 0;
        pointer-events: none;
        z-index: 20;
        transition: opacity 0.3s;
    }
    /* Grid background effect */
    .pipeline-container::before {
        content: '';
        position: absolute;
        inset: 0;
        background-image: 
            linear-gradient(to right, rgba(255,255,255,0.03) 1px, transparent 1px),
            linear-gradient(to bottom, rgba(255,255,255,0.03) 1px, transparent 1px);
        background-size: 30px 30px;
        mask-image: radial-gradient(circle at center, black 40%, transparent 80%);
        -webkit-mask-image: radial-gradient(circle at center, black 40%, transparent 80%);
        pointer-events: none;
        transform: translateZ(-20px);
    }
    [data-theme="light"] .pipeline-container {
        background: rgba(248, 250, 252, 0.5);
    }
    [data-theme="light"] .pipeline-container::before {
        background-image: 
            linear-gradient(to right, rgba(0,0,0,0.04) 1px, transparent 1px),
            linear-gradient(to bottom, rgba(0,0,0,0.04) 1px, transparent 1px);
    }

    .tx-card {
        width: 200px;
        padding: 1.25rem;
        background: var(--bg-elevated); /* Solid contrast */
        border: 1px solid var(--border-color);
        border-radius: 16px;
        box-shadow: 0 10px 30px rgba(0,0,0,0.25);
        position: absolute;
        left: 0;
        z-index: 10; /* Above engine core */
        font-family: 'JetBrains Mono', monospace;
        font-size: 0.85rem;
        will-change: transform, border-color, box-shadow, opacity;
        opacity: 0;
        transform: translateZ(30px); /* Popping out in 3D */
        overflow: hidden;
    }
    .tx-card-1 { animation: slide-tx-1 9s infinite cubic-bezier(0.25, 1, 0.5, 1); }
    .tx-card-2 { animation: slide-tx-2 9s infinite cubic-bezier(0.25, 1, 0.5, 1) 4.5s; }
    
    .matrix-bg {
        position: absolute;
        inset: 0;
        background: rgba(56, 189, 248, 0.05);
        color: rgba(56, 189, 248, 0.3);
        font-size: 8px;
        word-wrap: break-word;
        line-height: 8px;
        pointer-events: none;
        z-index: -1;
        opacity: 0;
    }
    .tx-card-1 .matrix-bg { animation: matrix-flicker 9s infinite; }
    .tx-card-2 .matrix-bg { animation: matrix-flicker 9s infinite 4.5s; }
    
    @keyframes matrix-flicker {
        0%, 30% { opacity: 0; }
        35%, 45% { opacity: 1; }
        50%, 100% { opacity: 0; }
    }

    .tx-amount { font-size: 1.25rem; font-weight: 800; color: var(--text-primary); margin-bottom: 0.5rem; letter-spacing: -0.05em; }
    .tx-details { color: var(--text-muted); line-height: 1.4; }
    .tx-badge { 
        display: inline-flex; align-items: center; justify-content: center;
        padding: 0.3rem 0.6rem; border-radius: 6px; 
        font-size: 0.7rem; font-weight: 800; margin-top: 1rem;
        opacity: 0;
        width: 100%;
        box-sizing: border-box;
        letter-spacing: 0.05em;
        text-transform: uppercase;
    }
    
    /* Advanced Engine Core */
    .engine-core {
        position: absolute;
        left: 50%;
        margin-left: -75px;
        width: 150px;
        height: 150px;
        border-radius: 50%;
        border: 2px dashed rgba(234, 88, 12, 0.4);
        display: flex;
        align-items: center;
        justify-content: center;
        z-index: 5; /* Below cards */
        animation: spin-slow 15s linear infinite;
        transform: translateZ(10px);
    }
    .engine-core::before {
        content: '';
        position: absolute;
        inset: -20px;
        border-radius: 50%;
        border: 1px solid rgba(56, 189, 248, 0.2);
        border-left: 2px solid rgba(56, 189, 248, 0.8);
        animation: spin-reverse 8s linear infinite;
    }
    .engine-core::after {
        content: '';
        position: absolute;
        inset: 10px;
        border-radius: 50%;
        border: 1px dotted var(--primary, #ea580c);
        animation: spin-slow 10s linear infinite;
    }
    .engine-center {
        width: 60px;
        height: 60px;
        background: var(--bg-card);
        border-radius: 50%;
        border: 2px solid var(--primary, #ea580c);
        display: flex;
        align-items: center;
        justify-content: center;
        box-shadow: 0 0 30px rgba(234, 88, 12, 0.3);
        animation: spin-reverse 10s cubic-bezier(0.4, 0, 0.2, 1) infinite;
    }
    
    /* Smooth Scanner Beam with Gradient Tail */
    .scanner-beam {
        position: absolute;
        top: 0;
        bottom: 0;
        width: 150px;
        background: linear-gradient(to right, transparent, rgba(56, 189, 248, 0.05) 50%, rgba(56, 189, 248, 0.9) 100%);
        left: 0;
        opacity: 0;
        z-index: 15; /* Above cards */
        will-change: transform, opacity;
        pointer-events: none;
        transform: translateZ(40px); /* Popping out highly */
    }
    .scanner-beam::after {
        content: '';
        position: absolute;
        top: 0; bottom: 0; right: 0;
        width: 3px;
        background: #38bdf8;
        box-shadow: 0 0 25px #38bdf8, 0 0 50px #38bdf8;
    }
    .beam-1 { animation: scan-beam 9s infinite 2s; }
    .beam-2 { animation: scan-beam 9s infinite 6.5s; }

    /* SVG Connectors */
    .connector-line {
        fill: none;
        stroke: rgba(234, 88, 12, 0.2);
        stroke-width: 2;
        stroke-dasharray: 10, 10;
        animation: dash-flow 2s linear infinite;
    }
    .pulse-line-1 { animation: dash-flow 2s linear infinite, line-flash-1 9s infinite cubic-bezier(0.25, 1, 0.5, 1); }
    .pulse-line-2 { animation: dash-flow-reverse 2s linear infinite, line-flash-2 9s infinite cubic-bezier(0.25, 1, 0.5, 1) 4.5s; }
    
    @keyframes dash-flow { to { stroke-dashoffset: -20; } }
    @keyframes dash-flow-reverse { to { stroke-dashoffset: 20; } }
    @keyframes line-flash-1 { 
        0%, 25% { stroke: rgba(234,88,12,0.2); stroke-width: 2; filter: none; } 
        28%, 45% { stroke: #ea580c; stroke-width: 4; filter: drop-shadow(0 0 8px #ea580c); } 
        55%, 100% { stroke: rgba(234,88,12,0.2); stroke-width: 2; filter: none; } 
    }
    @keyframes line-flash-2 { 
        0%, 25% { stroke: rgba(234,88,12,0.2); stroke-width: 2; filter: none; } 
        28%, 45% { stroke: #10b981; stroke-width: 4; filter: drop-shadow(0 0 8px #10b981); } 
        55%, 100% { stroke: rgba(234,88,12,0.2); stroke-width: 2; filter: none; } 
    }

    @keyframes spin-slow { 100% { transform: rotate(360deg); } }
    @keyframes spin-reverse { 100% { transform: rotate(-360deg); } }
    
    /* Hardware Accelerated Translations with Heavy Shake */
    @keyframes slide-tx-1 {
        0% { transform: translate3d(-250px, 0, 30px) scale(0.9); opacity: 0; border-color: var(--border-color); }
        10% { opacity: 1; transform: translate3d(-100px, 0, 30px) scale(1); }
        30% { transform: translate3d(calc(450px - 100px), 0, 30px) scale(1); border-color: var(--border-color); } /* Center */
        45% { transform: translate3d(calc(450px - 100px), 0, 30px) scale(1); border-color: #ef4444; box-shadow: 0 0 40px rgba(239, 68, 68, 0.6); } /* High Risk Flash */
        46% { transform: translate3d(calc(450px - 110px), 10px, 30px) rotate(-8deg) scale(0.95); } /* Violent shake start */
        48% { transform: translate3d(calc(450px - 90px), -10px, 30px) rotate(8deg) scale(1.05); } 
        50% { transform: translate3d(calc(450px - 105px), 5px, 30px) rotate(-5deg) scale(0.98); } 
        52% { transform: translate3d(calc(450px - 95px), -5px, 30px) rotate(5deg) scale(1.02); } 
        55% { transform: translate3d(calc(450px - 100px), 0, 30px) rotate(0) scale(1); } /* Shake end */
        80% { transform: translate3d(calc(450px - 100px), 200px, 30px) rotate(15deg) scale(0.8); opacity: 0; } /* Rejected Drop */
        100% { transform: translate3d(calc(450px - 100px), 200px, 30px); opacity: 0; }
    }
    
    @keyframes slide-tx-2 {
        0% { transform: translate3d(-250px, 0, 30px) scale(0.9); opacity: 0; border-color: var(--border-color); }
        10% { opacity: 1; transform: translate3d(-100px, 0, 30px) scale(1); }
        30% { transform: translate3d(calc(450px - 100px), 0, 30px) scale(1); border-color: var(--border-color); } /* Center */
        45% { transform: translate3d(calc(450px - 100px), 0, 30px) scale(1); border-color: #10b981; box-shadow: 0 0 40px rgba(16, 185, 129, 0.4); } /* Safe Flash */
        80% { transform: translate3d(1000px, 0, 30px) scale(1); opacity: 1; } /* Cleared Path Slide Right */
        90% { transform: translate3d(1200px, 0, 30px); opacity: 0; }
        100% { transform: translate3d(1200px, 0, 30px); opacity: 0; }
    }

    @keyframes scan-beam {
        0% { transform: translate3d(150px, 0, 40px); opacity: 0; }
        10% { opacity: 1; }
        30% { transform: translate3d(600px, 0, 40px); opacity: 1; }
        45% { transform: translate3d(700px, 0, 40px); opacity: 0; }
        100% { transform: translate3d(700px, 0, 40px); opacity: 0; }
    }
    
    .tx-1-badge { animation: show-badge-1 9s infinite; background: rgba(239, 68, 68, 0.15); color: #ef4444; border: 1px solid rgba(239, 68, 68, 0.5); }
    .tx-2-badge { animation: show-badge-2 9s infinite 4.5s; background: rgba(16, 185, 129, 0.15); color: #10b981; border: 1px solid rgba(16, 185, 129, 0.5); }
    
    /* Stamp effect for Blocked */
    @keyframes show-badge-1 { 
        0%, 45% { opacity: 0; transform: scale(3); } 
        48% { opacity: 1; transform: scale(0.9); }
        50%, 100% { opacity: 1; transform: scale(1); } 
    }
    @keyframes show-badge-2 { 
        0%, 45% { opacity: 0; transform: scale(0.8); } 
        48%, 100% { opacity: 1; transform: scale(1); } 
    }

    /* Bento Grid Features */
    .bento-section {
        max-width: 1200px;
        margin: 5rem auto;
        padding: 0 2rem;
    }
    .bento-grid {
        display: grid;
        grid-template-columns: repeat(auto-fit, minmax(280px, 1fr));
        gap: 1.5rem;
    }
    .bento-card {
        background: var(--card-bg);
        border: 1px solid var(--border-color);
        border-radius: 24px;
        padding: 2rem;
        position: relative;
        overflow: hidden;
        opacity: 0;
        transform: perspective(1000px) rotateX(20deg) translateY(60px);
        transition: opacity 0.8s cubic-bezier(0.2, 0.8, 0.2, 1), transform 0.8s cubic-bezier(0.2, 0.8, 0.2, 1), box-shadow 0.3s ease, border-color 0.3s ease;
    }
    .bento-card.active {
        opacity: 1;
        transform: perspective(1000px) rotateX(0deg) translateY(0);
    }
    .bento-card:hover {
        transform: perspective(1000px) rotateX(0deg) translateY(-5px);
        box-shadow: var(--shadow-lg);
        border-color: var(--primary, #ea580c);
    }
    /* Staggered delays for children */
    .bento-card:nth-child(1) { transition-delay: 0s, 0s, 0s, 0s; }
    .bento-card:nth-child(2) { transition-delay: 0.15s, 0.15s, 0s, 0s; }
    .bento-card:nth-child(3) { transition-delay: 0.3s, 0.3s, 0s, 0s; }
    .bento-card:nth-child(4) { transition-delay: 0.45s, 0.45s, 0s, 0s; }
    .bento-icon {
        width: 48px;
        height: 48px;
        border-radius: 12px;
        background: rgba(234, 88, 12, 0.1);
        color: var(--primary, #ea580c);
        display: flex;
        align-items: center;
        justify-content: center;
        margin-bottom: 1.5rem;
    }
    .bento-title {
        font-size: 1.25rem;
        font-weight: 700;
        margin-bottom: 0.75rem;
    }
    .bento-desc {
        color: var(--text-secondary);
        font-size: 0.95rem;
        line-height: 1.6;
    }

    /* Infinite Marquee */
    .marquee-container {
        width: 100%;
        overflow: hidden;
        background: var(--card-bg);
        border-top: 1px solid var(--border-color);
        border-bottom: 1px solid var(--border-color);
        padding: 1.5rem 0;
        margin-top: 5rem;
        display: flex;
        white-space: nowrap;
    }
    .marquee-content {
        display: inline-flex;
        animation: scroll-marquee 20s linear infinite;
    }
    .marquee-item {
        font-family: 'JetBrains Mono', monospace;
        font-size: 1.1rem;
        font-weight: 600;
        color: var(--text-muted);
        margin: 0 2rem;
        display: flex;
        align-items: center;
        gap: 0.5rem;
    }
    .marquee-dot {
        width: 6px;
        height: 6px;
        border-radius: 50%;
        background: var(--primary, #ea580c);
    }
    @keyframes scroll-marquee {
        0% { transform: translateX(0); }
        100% { transform: translateX(-50%); }
    }

    /* Intersection Observer Fades */
    .reveal {
        opacity: 0;
        transform: translateY(40px);
        transition: all 0.8s cubic-bezier(0.5, 0, 0, 1);
    }
    .reveal.active {
        opacity: 1;
        transform: translateY(0);
    }

    /* Mobile Responsive Sizing & GPU Performance Tuning */
    @media (max-width: 768px) {
        .hero-section {
            padding: 1.25rem 1rem 0;
        }
        .hero-glow {
            width: 340px;
            height: 340px;
        }
        .hero-title {
            font-size: clamp(1.95rem, 8.2vw, 2.65rem);
            margin-bottom: 0.9rem;
        }
        .hero-subtitle {
            font-size: 0.94rem;
            margin-bottom: 1.35rem;
            max-width: 100%;
            animation: fade-up 0.45s cubic-bezier(0.2, 0.8, 0.2, 1) 0.08s forwards;
            opacity: 0;
            transform: translateY(16px);
        }
        .hero-actions {
            gap: 0.6rem !important;
            width: 100%;
            max-width: 344px;
        }
        .hero-cta {
            width: 100%;
            padding: 0.78rem 1.5rem;
            font-size: 0.95rem;
            animation: fade-up 0.45s cubic-bezier(0.2, 0.8, 0.2, 1) 0.14s forwards;
            opacity: 0;
            transform: translateY(16px);
        }
        .hero-cta-secondary {
            flex: 1 1 0;
            min-width: 0;
            height: 40px;
            padding: 0 0.7rem;
            font-size: clamp(0.74rem, 3.2vw, 0.83rem);
            gap: 0.35rem;
            white-space: nowrap;
            box-sizing: border-box;
            backdrop-filter: none;
            -webkit-backdrop-filter: none;
            animation: fade-up 0.45s cubic-bezier(0.2, 0.8, 0.2, 1) 0.2s forwards;
            opacity: 0;
            transform: translateY(16px);
        }
        .hero-cta-secondary svg {
            width: 13px;
            height: 13px;
        }
        .pipeline-wrapper {
            margin: 1.5rem auto 2.5rem;
            perspective: none;
            animation: fade-up 0.5s cubic-bezier(0.2, 0.8, 0.2, 1) 0.26s forwards;
            opacity: 0;
            transform: translateY(16px);
        }
        .pipeline-container {
            height: 210px;
            border-radius: 18px;
            backdrop-filter: none;
            -webkit-backdrop-filter: none;
            background: rgba(15, 23, 42, 0.78);
            transform-style: flat;
        }
        [data-theme="light"] .pipeline-container {
            background: rgba(248, 250, 252, 0.92);
        }
        .pulse-line-1,
        .pulse-line-2 {
            animation: dash-flow 2s linear infinite;
            filter: none !important;
        }
        .bento-card {
            padding: 1.25rem;
            border-radius: 16px;
            transform: translateY(14px);
            transition: opacity 0.35s ease-out, transform 0.35s ease-out;
            transition-delay: 0s !important;
        }
        .bento-card.active {
            transform: translateY(0);
        }
        .engine-core {
            width: 96px;
            height: 96px;
            margin-left: -48px;
        }
        .engine-core::before {
            inset: -12px;
        }
        .engine-core::after {
            inset: 7px;
        }
        .engine-center {
            width: 40px;
            height: 40px;
        }
        .engine-center svg {
            width: 16px;
            height: 16px;
        }
        .tx-card {
            width: 144px;
            padding: 0.75rem;
            border-radius: 12px;
            font-size: 0.72rem;
            left: 50%;
            margin-left: -72px;
        }
        .tx-card-1 {
            animation: slide-tx-1-mobile 9s infinite cubic-bezier(0.25, 1, 0.5, 1);
        }
        .tx-card-2 {
            animation: slide-tx-2-mobile 9s infinite cubic-bezier(0.25, 1, 0.5, 1) 4.5s;
        }
        .beam-1 {
            animation: scan-beam-mobile 9s infinite 2s;
        }
        .beam-2 {
            animation: scan-beam-mobile 9s infinite 6.5s;
        }
        .scanner-beam {
            width: 90px;
            left: 50%;
            margin-left: -45px;
        }
        .tx-amount {
            font-size: 0.96rem;
            margin-bottom: 0.3rem;
        }
        .tx-badge {
            font-size: 0.62rem;
            padding: 0.22rem 0.45rem;
            margin-top: 0.55rem;
        }
        @keyframes slide-tx-1-mobile {
            0% { transform: translate3d(-210px, 0, 30px) scale(0.9); opacity: 0; border-color: var(--border-color); }
            10% { opacity: 1; transform: translate3d(-110px, 0, 30px) scale(1); }
            30% { transform: translate3d(0, 0, 30px) scale(1); border-color: var(--border-color); }
            45% { transform: translate3d(0, 0, 30px) scale(1); border-color: #ef4444; box-shadow: 0 0 28px rgba(239, 68, 68, 0.55); }
            46% { transform: translate3d(-8px, 6px, 30px) rotate(-6deg) scale(0.96); }
            48% { transform: translate3d(8px, -6px, 30px) rotate(6deg) scale(1.03); }
            50% { transform: translate3d(-5px, 4px, 30px) rotate(-4deg) scale(0.98); }
            52% { transform: translate3d(5px, -4px, 30px) rotate(4deg) scale(1.01); }
            55% { transform: translate3d(0, 0, 30px) rotate(0) scale(1); }
            80% { transform: translate3d(0, 140px, 30px) rotate(12deg) scale(0.8); opacity: 0; }
            100% { transform: translate3d(0, 140px, 30px); opacity: 0; }
        }
        @keyframes slide-tx-2-mobile {
            0% { transform: translate3d(-210px, 0, 30px) scale(0.9); opacity: 0; border-color: var(--border-color); }
            10% { opacity: 1; transform: translate3d(-110px, 0, 30px) scale(1); }
            30% { transform: translate3d(0, 0, 30px) scale(1); border-color: var(--border-color); }
            45% { transform: translate3d(0, 0, 30px) scale(1); border-color: #10b981; box-shadow: 0 0 28px rgba(16, 185, 129, 0.4); }
            80% { transform: translate3d(220px, 0, 30px) scale(1); opacity: 1; }
            90% { transform: translate3d(280px, 0, 30px); opacity: 0; }
            100% { transform: translate3d(280px, 0, 30px); opacity: 0; }
        }
        @keyframes scan-beam-mobile {
            0% { transform: translate3d(-90px, 0, 40px); opacity: 0; }
            15% { opacity: 1; }
            35% { transform: translate3d(55px, 0, 40px); opacity: 1; }
            50% { transform: translate3d(110px, 0, 40px); opacity: 0; }
            100% { transform: translate3d(110px, 0, 40px); opacity: 0; }
        }
        .bento-section {
            margin: 2.25rem auto;
            padding: 0 1rem;
        }
        .bento-grid {
            grid-template-columns: 1fr;
            gap: 0.9rem;
        }
        .bento-card {
            padding: 1.25rem;
            border-radius: 16px;
        }
        .bento-icon {
            width: 36px;
            height: 36px;
            border-radius: 10px;
            margin-bottom: 0.85rem;
        }
        .bento-icon svg {
            width: 18px;
            height: 18px;
        }
        .bento-title {
            font-size: 1.05rem;
            margin-bottom: 0.4rem;
        }
        .bento-desc {
            font-size: 0.86rem;
        }
        .marquee-container {
            margin-top: 2.25rem;
            padding: 1rem 0;
        }
        .marquee-item {
            font-size: 0.86rem;
            margin-right: 1.75rem;
        }
    }
</style>

<div class="landing-wrapper">
    <!-- Neural Particles Canvas -->
    <canvas id="neural-canvas" style="position:absolute; top:0; left:0; width:100%; height:90vh; pointer-events:none; z-index:0;"></canvas>

    <!-- Hero Section -->
    <section class="hero-section">
        <div class="hero-glow"></div>
        <button type="button" class="hero-whatsnew-pill" onclick="openWhatsNewModal()" title="Click to inspect recent security & architecture improvements">
            <span class="hero-whatsnew-tag">v2.0</span>
            <span>Security &amp; Concurrency Upgrades</span>
            <span class="hero-whatsnew-cta">What's New &rarr;</span>
        </button>
        <h1 class="hero-title"><span id="glitch-title">Autonomous Financial<br>Integrity & Security.</span></h1>
        <p class="hero-subtitle">Enterprise-grade fraud detection intercepting digital transactions in real-time. Driven by composite heuristics, ACID rollbacks, and Core Java.</p>
        
        <div class="hero-actions" style="display: flex; gap: 0.85rem; align-items: center; justify-content: center; flex-wrap: wrap; z-index: 10;">
            <a href="<%= dashLink %>" class="hero-cta"><%= btnText %></a>
            <a href="architecture.jsp" class="hero-cta-secondary">
                <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><polygon points="12 2 2 7 12 12 22 7 12 2"/><polyline points="2 17 12 22 22 17"/><polyline points="2 12 12 17 22 12"/></svg>
                <span>View Architecture</span>
            </a>
            <% if (isDemoInstance) { %>
                <a href="<%= mainSiteUrl %>" class="hero-cta-secondary" style="border-color: rgba(245, 158, 11, 0.45); color: #f59e0b;">
                    <span>Main App &nearr;</span>
                </a>
            <% } else { %>
                <a href="<%= demoSiteUrl %>" class="hero-cta-secondary" style="border-color: rgba(56, 189, 248, 0.45);">
                    <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect x="2" y="7" width="20" height="10" rx="5"/><circle cx="16" cy="12" r="2.5" fill="currentColor"/></svg>
                    <span>Try Demo Mode</span>
                </a>
            <% } %>
        </div>

        <!-- Animated Data Pipeline -->
        <div class="pipeline-wrapper">
            <div class="pipeline-container" id="pipeline-box">
                <div class="pipeline-glare" id="pipeline-glare"></div>
                
                <svg class="data-connector" viewBox="0 0 900 320" style="position:absolute; inset:0; z-index:4; pointer-events:none;">
                    <path d="M -50 160 C 200 160, 200 160, 450 160" class="connector-line pulse-line-1"></path>
                    <path d="M 950 160 C 700 160, 700 160, 450 160" class="connector-line pulse-line-2"></path>
                </svg>

                <!-- Transaction 1: High Risk -->
                <div class="tx-card tx-card-1">
                    <div class="matrix-bg">1001011010110110010101010100110001011010101110101001010101001010101101010101101100101010101001100010110101011101010010101010010101</div>
                    <div class="tx-amount">₹ 4,50,000</div>
                    <div class="tx-details">UPI &rarr; VPA: suspect@ybl</div>
                    <div class="tx-badge tx-1-badge">BLOCKED (Score: 85)</div>
                </div>
                
                <!-- Transaction 2: Safe -->
                <div class="tx-card tx-card-2">
                    <div class="matrix-bg">001010100010101010001101010101001001010101000101011101010100101010100010101010001101010101001001010101000101011101010100101</div>
                    <div class="tx-amount">₹ 1,250</div>
                    <div class="tx-details">IMPS &rarr; Swiggy Instamart</div>
                    <div class="tx-badge tx-2-badge">CLEARED (Score: 12)</div>
                </div>

                <div class="engine-core">
                    <div class="engine-center">
                        <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="var(--primary, #ea580c)" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                            <path d="M6 3h12"/><path d="M6 8h12"/><path d="M6 13h3c3.314 0 6-2.686 6-6s-2.686-6-6-6H6"/><path d="M6 13l8.5 8"/>
                        </svg>
                    </div>
                </div>
                
                <div class="scanner-beam beam-1"></div>
                <div class="scanner-beam beam-2"></div>
            </div>
        </div>
    </section>

    <!-- Features Bento Grid -->
    <section class="bento-section">
        <div class="bento-grid">
            <div class="bento-card reveal">
                <div class="bento-icon">
                    <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="12" r="10"/><polyline points="12 6 12 12 16 14"/></svg>
                </div>
                <h3 class="bento-title">&lt;10ms Scoring Latency</h3>
                <p class="bento-desc">Parallel multithreaded evaluation ensures transactions are scored and triaged before payment gateway timeouts occur.</p>
            </div>
            <div class="bento-card reveal">
                <div class="bento-icon">
                    <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z"/></svg>
                </div>
                <h3 class="bento-title">7 Composite Heuristics</h3>
                <p class="bento-desc">Strategy Pattern engine evaluating velocity bursts, geolocation, unusual hours, and high-amount deviations instantly.</p>
            </div>
            <div class="bento-card reveal">
                <div class="bento-icon">
                    <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M21 16V8a2 2 0 0 0-1-1.73l-7-4a2 2 0 0 0-2 0l-7 4A2 2 0 0 0 3 8v8a2 2 0 0 0 1 1.73l7 4a2 2 0 0 0 2 0l7-4A2 2 0 0 0 21 16z"/><polyline points="3.27 6.96 12 12.01 20.73 6.96"/><line x1="12" y1="22.08" x2="12" y2="12"/></svg>
                </div>
                <h3 class="bento-title">ACID Transaction Rollback</h3>
                <p class="bento-desc">Strict JDBC boundary checks. High-risk profiles trigger immediate connection rollbacks, guaranteeing absolute financial atomicity.</p>
            </div>
            <div class="bento-card reveal">
                <div class="bento-icon">
                    <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="2" y="2" width="20" height="8" rx="2" ry="2"/><rect x="2" y="14" width="20" height="8" rx="2" ry="2"/><line x1="6" y1="6" x2="6.01" y2="6"/><line x1="6" y1="18" x2="6.01" y2="18"/></svg>
                </div>
                <h3 class="bento-title">Dual-Mode Resilience</h3>
                <p class="bento-desc">Production MySQL 8.0 cluster with a seamless, zero-downtime automatic failover to an in-memory H2 database engine.</p>
            </div>
        </div>
    </section>

    <!-- Infinite Tech Marquee -->
    <div class="marquee-container reveal">
        <div class="marquee-content">
            <!-- Original Set -->
            <span class="marquee-item"><span class="marquee-dot"></span> Core Java 25</span>
            <span class="marquee-item"><span class="marquee-dot"></span> Jakarta Servlets 6.0</span>
            <span class="marquee-item"><span class="marquee-dot"></span> MySQL 8.0</span>
            <span class="marquee-item"><span class="marquee-dot"></span> In-Memory H2</span>
            <span class="marquee-item"><span class="marquee-dot"></span> Pure Vanilla CSS</span>
            <span class="marquee-item"><span class="marquee-dot"></span> JDBC DAO</span>
            <span class="marquee-item"><span class="marquee-dot"></span> Tomcat 10.1</span>
            <!-- Duplicated Set for infinite loop -->
            <span class="marquee-item"><span class="marquee-dot"></span> Core Java 25</span>
            <span class="marquee-item"><span class="marquee-dot"></span> Jakarta Servlets 6.0</span>
            <span class="marquee-item"><span class="marquee-dot"></span> MySQL 8.0</span>
            <span class="marquee-item"><span class="marquee-dot"></span> In-Memory H2</span>
            <span class="marquee-item"><span class="marquee-dot"></span> Pure Vanilla CSS</span>
            <span class="marquee-item"><span class="marquee-dot"></span> JDBC DAO</span>
            <span class="marquee-item"><span class="marquee-dot"></span> Tomcat 10.1</span>
        </div>
    </div>
</div>

<script>
    document.addEventListener("DOMContentLoaded", function() {
        const isMobileViewport = window.innerWidth <= 768;
        const prefersReducedMotion = window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches;
        const hasFinePointer = window.matchMedia && window.matchMedia('(pointer: fine)').matches;

        // --- 1. Smooth Scrambled Text Reveal (Desktop & Mobile, locked height to prevent layout shifts) ---
        const titleSpan = document.getElementById('glitch-title');
        if (titleSpan) {
            if (prefersReducedMotion) {
                titleSpan.style.opacity = 1;
            } else {
                const originalText = titleSpan.innerHTML;
                const textParts = originalText.split('<br>');
                const chars = '!<>-_\\/[]{}—=+*^?#_';
                // Lock vertical space once before animating so surrounding elements never jump
                titleSpan.style.minHeight = titleSpan.offsetHeight + 'px';
                titleSpan.style.opacity = 1;

                const totalDuration = 520; // crisp ~0.5s glitch reveal
                let startTs = null;
                let lastTick = 0;

                function stepScramble(ts) {
                    if (!startTs) startTs = ts;
                    const elapsed = ts - startTs;
                    if (elapsed >= totalDuration) {
                        titleSpan.innerHTML = originalText;
                        titleSpan.style.minHeight = '';
                        return;
                    }
                    if (ts - lastTick >= 32) {
                        lastTick = ts;
                        const progress = elapsed / totalDuration;
                        const p1Len = (textParts[0] || '').length;
                        const p2Len = (textParts[1] || '').length;
                        const p1Count = Math.floor(p1Len * Math.min(1, progress * 1.25));
                        const p2Count = Math.floor(p2Len * Math.max(0, (progress - 0.2) / 0.8));

                        let p1 = '';
                        for (let i = 0; i < p1Len; i++) {
                            const ch = textParts[0][i];
                            p1 += (i < p1Count || ch === ' ') ? ch : chars[Math.floor(Math.random() * chars.length)];
                        }
                        let p2 = '';
                        for (let i = 0; i < p2Len; i++) {
                            const ch = textParts[1][i];
                            p2 += (i < p2Count || ch === ' ') ? ch : chars[Math.floor(Math.random() * chars.length)];
                        }
                        titleSpan.innerHTML = p1 + '<br>' + p2;
                    }
                    requestAnimationFrame(stepScramble);
                }
                requestAnimationFrame(stepScramble);
            }
        }

        // --- 2. Interactive 3D Glass Tilt & Dynamic Spotlight (rAF-coalesced for 120Hz-1000Hz pointers) ---
        const box = document.getElementById('pipeline-box');
        const glare = document.getElementById('pipeline-glare');
        const heroSection = document.querySelector('.hero-section');
        const heroGlow = document.querySelector('.hero-glow');

        if (hasFinePointer && !isMobileViewport && box && glare) {
            let tiltRaf = 0;
            let tiltX = 0, tiltY = 0;
            box.addEventListener('mousemove', (e) => {
                tiltX = e.clientX;
                tiltY = e.clientY;
                if (tiltRaf) return;
                tiltRaf = requestAnimationFrame(() => {
                    tiltRaf = 0;
                    const rect = box.getBoundingClientRect();
                    const x = tiltX - rect.left;
                    const y = tiltY - rect.top;
                    const rotateX = ((y - rect.height / 2) / (rect.height / 2)) * -10;
                    const rotateY = ((x - rect.width / 2) / (rect.width / 2)) * 10;
                    box.style.transform = `rotateX(${rotateX.toFixed(2)}deg) rotateY(${rotateY.toFixed(2)}deg)`;
                    glare.style.opacity = 1;
                    glare.style.background = `radial-gradient(circle at ${x.toFixed(0)}px ${y.toFixed(0)}px, rgba(255,255,255,0.15) 0%, transparent 60%)`;
                });
            }, { passive: true });
            box.addEventListener('mouseleave', () => {
                if (tiltRaf) {
                    cancelAnimationFrame(tiltRaf);
                    tiltRaf = 0;
                }
                box.style.transform = 'rotateX(0) rotateY(0)';
                glare.style.opacity = 0;
            });
        }

        if (hasFinePointer && !isMobileViewport && heroSection && heroGlow) {
            let glowRaf = 0;
            let glowTargetX = 0, glowTargetY = 0;
            heroSection.addEventListener('mousemove', (e) => {
                glowTargetX = e.clientX;
                glowTargetY = e.clientY;
                if (glowRaf) return;
                glowRaf = requestAnimationFrame(() => {
                    glowRaf = 0;
                    const rect = heroSection.getBoundingClientRect();
                    const gx = glowTargetX - rect.left;
                    const gy = glowTargetY - rect.top;
                    heroGlow.style.transform = `translate3d(${gx.toFixed(1)}px, ${gy.toFixed(1)}px, 0) translate(-50%, -50%)`;
                });
            }, { passive: true });
        }

        // --- 3. High-Refresh-Rate Neural Particles (Native 60/120/144/240Hz rAF + Delta-Time + Batched Draw + HiDPI) ---
        const canvas = document.getElementById('neural-canvas');
        if (canvas && !prefersReducedMotion) {
            const ctx = canvas.getContext('2d', { alpha: true });
            let width = 0, height = 0, dpr = 1;
            let cachedPrimaryColor = '#ea580c';
            let heroVisible = true;
            let lastFrameTime = 0;
            const connectionDist = isMobileViewport ? 90 : 105;
            const connectionDistSq = connectionDist * connectionDist;
            const particleCount = isMobileViewport ? 14 : 42;
            const particles = [];

            function refreshCachedColor() {
                const val = getComputedStyle(document.documentElement).getPropertyValue('--primary').trim();
                if (val) cachedPrimaryColor = val;
            }
            refreshCachedColor();

            const themeObserver = new MutationObserver(refreshCachedColor);
            themeObserver.observe(document.documentElement, { attributes: true, attributeFilter: ['data-theme'] });

            function resize() {
                dpr = Math.min(window.devicePixelRatio || 1, 2);
                width = window.innerWidth;
                height = (heroSection && heroSection.offsetHeight) ? heroSection.offsetHeight : Math.round(window.innerHeight * 0.85);
                canvas.width = Math.round(width * dpr);
                canvas.height = Math.round(height * dpr);
                canvas.style.width = width + 'px';
                canvas.style.height = height + 'px';
                ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
            }
            let resizePending = false;
            window.addEventListener('resize', () => {
                if (!resizePending) {
                    resizePending = true;
                    requestAnimationFrame(() => {
                        resize();
                        resizePending = false;
                    });
                }
            }, { passive: true });
            resize();

            class Particle {
                constructor() {
                    this.x = Math.random() * width;
                    this.y = Math.random() * height;
                    this.vx = (Math.random() - 0.5) * 0.48;
                    this.vy = (Math.random() - 0.5) * 0.48;
                    this.radius = Math.random() * 1.4 + 0.6;
                }
                update(dt) {
                    this.x += this.vx * dt;
                    this.y += this.vy * dt;
                    if (this.x < 0) { this.x = 0; this.vx = -this.vx; }
                    else if (this.x > width) { this.x = width; this.vx = -this.vx; }
                    if (this.y < 0) { this.y = 0; this.vy = -this.vy; }
                    else if (this.y > height) { this.y = height; this.vy = -this.vy; }
                }
            }

            for (let i = 0; i < particleCount; i++) {
                particles.push(new Particle());
            }

            const heroVisibilityObserver = new IntersectionObserver((entries) => {
                heroVisible = entries[0] ? entries[0].isIntersecting : true;
                if (heroVisible) lastFrameTime = 0;
            }, { threshold: 0.01 });
            if (heroSection) heroVisibilityObserver.observe(heroSection);

            document.addEventListener('visibilitychange', () => {
                if (!document.hidden) lastFrameTime = 0;
            });

            function animate(now) {
                requestAnimationFrame(animate);
                if (!heroVisible || document.hidden) return;

                // Normalize physics to 60Hz baseline so motion speed stays identical on 60Hz, 90Hz, 120Hz, 144Hz, and 240Hz
                const dt = lastFrameTime ? Math.min((now - lastFrameTime) / 16.6667, 2.5) : 1;
                lastFrameTime = now;

                ctx.clearRect(0, 0, width, height);
                ctx.fillStyle = cachedPrimaryColor;
                ctx.strokeStyle = cachedPrimaryColor;
                ctx.lineWidth = 0.6;

                // Batch all particle circles into a single path fill
                ctx.globalAlpha = 0.42;
                ctx.beginPath();
                for (let i = 0; i < particles.length; i++) {
                    const p = particles[i];
                    p.update(dt);
                    ctx.moveTo(p.x + p.radius, p.y);
                    ctx.arc(p.x, p.y, p.radius, 0, Math.PI * 2);
                }
                ctx.fill();

                // Batch connecting edges into 3 opacity buckets instead of O(N^2) stroke calls
                const nearEdges = [];
                const midEdges = [];
                const farEdges = [];
                const t1 = connectionDistSq * 0.25;
                const t2 = connectionDistSq * 0.6;

                for (let i = 0; i < particles.length; i++) {
                    const p = particles[i];
                    for (let j = i + 1; j < particles.length; j++) {
                        const q = particles[j];
                        const dx = p.x - q.x;
                        const dy = p.y - q.y;
                        const distSq = dx * dx + dy * dy;
                        if (distSq < connectionDistSq) {
                            if (distSq < t1) nearEdges.push(p, q);
                            else if (distSq < t2) midEdges.push(p, q);
                            else farEdges.push(p, q);
                        }
                    }
                }

                const buckets = [
                    [nearEdges, 0.55],
                    [midEdges, 0.3],
                    [farEdges, 0.12]
                ];
                for (let b = 0; b < buckets.length; b++) {
                    const list = buckets[b][0];
                    if (list.length === 0) continue;
                    ctx.globalAlpha = buckets[b][1];
                    ctx.beginPath();
                    for (let k = 0; k < list.length; k += 2) {
                        ctx.moveTo(list[k].x, list[k].y);
                        ctx.lineTo(list[k + 1].x, list[k + 1].y);
                    }
                    ctx.stroke();
                }
            }
            requestAnimationFrame(animate);
        }

        // --- 4. Intersection Observer for Scroll Fades ---
        const observer = new IntersectionObserver((entries) => {
            entries.forEach(entry => {
                if (entry.isIntersecting) {
                    entry.target.classList.add('active');
                    observer.unobserve(entry.target);
                }
            });
        }, { threshold: 0.08 });

        document.querySelectorAll('.reveal').forEach(el => {
            observer.observe(el);
        });
    });
</script>

<jsp:include page="/views/common/footer.jsp" />
