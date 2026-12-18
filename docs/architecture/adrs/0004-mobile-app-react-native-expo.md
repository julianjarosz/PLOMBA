# 4. Mobile App in React Native with Expo

Date: 2026-12-17

## Status

Accepted

## Context

The initial project proposal assumed a web-only React frontend. However, the core citizen workflow is reporting a place with a photo taken on-site and GPS location, requiring smooth access to the phone's camera, gallery, and GPS.

The team knows React and TypeScript, and everyone tests on iPhones.

Options considered:
1. Web app / PWA in React — single frontend for everyone, but limited and inconsistent camera/device access in mobile browsers, especially on iOS.
2. Native apps (Swift and Kotlin) — full device access, but two codebases and two new languages for the team.
3. React Native with Expo — single TypeScript codebase for iOS and Android, with ready-made modules for camera, gallery, and location.

## Decision

The citizen app is built with **React Native and Expo** (TypeScript). It is the sole channel for citizens: reporting, voting, proposing projects, and tracking status.

The Administrator and Space Manager panel remains a **React web application**, as those roles primarily work on desktop computers.

## Consequences

- Reuses the team's React and TypeScript skills across iOS and Android with one codebase.
- Camera, gallery, and location are handled by Expo modules; OS permission prompts must be declared in app config.
- Fast on-device demos via Expo Go without app store publishing.
- Native modules outside Expo Go (e.g. native Google Sign-In) and push notifications require a development build (a Mac or paid Apple Developer account on iOS, see ADR 2).
- Two frontends (mobile and web) to maintain, both consuming the same REST API.
- Change compared to the initial project proposal (web-only frontend).
