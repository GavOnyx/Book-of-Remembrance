# Book of Remembrance

An Android calendar and contacts app for recording your life. Plan your days, keep people in your life close, and write the record as you go — inspired by the Area Book / Preach My Gospel app.

**Stable release: 1.0.0.**

## Install

Download the APK from the [Releases](https://github.com/GavOnyx/Book-of-Remembrance/releases) page and install it on your phone.

## What it does

“For a Book of Remembrance we have written among us, according to the pattern given by the finger of God”

— Moses 6:46

## Intro

Welcome to the Book of Remembrance app (aka Remembrance). This was designed with the Area Book / Preach My Gospel app in mind as developed by the LDS church (contacts are integrated with events, and events can be marked as 'happened', etc). But this is not just a calendar app — it is a way to record and plan your life.

<img width="591" height="1280" alt="1000009961" src="https://github.com/user-attachments/assets/50087940-d206-4320-ad98-973070c20e2a" /> <img width="591" height="1280" alt="1000009962" src="https://github.com/user-attachments/assets/d359ca05-0169-4dbf-88d3-6d867463f2af" /> <img width="591" height="1280" alt="1000009963" src="https://github.com/user-attachments/assets/c0f61aea-aa0c-4970-b721-8eed496bfc27" /> <img width="591" height="1280" alt="1000009959" src="https://github.com/user-attachments/assets/6b61ac0e-986b-45d2-a9bd-aef695609427" /> <img width="591" height="1280" alt="1000009958" src="https://github.com/user-attachments/assets/22b3a63e-8247-466b-bdc0-828e5b990f22" /> <img width="591" height="1280" alt="1000009960" src="https://github.com/user-attachments/assets/c9680e87-554d-4a20-b2e9-2a48f87577d2" />


## The Home View

- A month overview shows how much of your day is scheduled/planned for.
- A donut chart shows how (or with whom) you spend your time.
- Any events with an unmarked status from the recent past are shown in a list.

## The Calendar View

- Tap on a blank space to add an event, or press the plus button.
- Tap on an event to view and/or edit the details.
- Events have titles, types, start/end times, statuses, locations, descriptions, and associated contacts. This allows for keeping a very detailed record of your life — including who you spend your time with.
- Press and hold an event to multi-select and/or bulk edit selected events.
- Press the Journal icon at the top left to access the Journal View

## The Journal View

- In the Journal view, a greater emphasis is placed on the details of events. Everything is saved as you type and update events. Use the Calendar view to plan your day and the Journal view to flush out the details.
- The large colored dot next to each event title is a drop down to select the Status (unmarked, happened, or didn't happen).  Tap an event title to edit it. The drop down to the right of the title is to select an event type. The start and end times are also selectable for editing. And tap on the 'add contacts' text or the 'with [contact name]' to update the associated contacts.
- Press the calendar button in the top left to access the calendar view.

## The Contacts View

- Import your phone's contacts via the 'sync' button on the top bar (or export contacts made in the app to your phone).
- Tap any contact to view its details.
- Press and hold a contact to multi-select to merge or bulk edit.
- Set a contact's relationship while editing for clear sorting and management.
- A list of all the events associated with a contact is shown below the contact's details.

## Settings

- Change the app appearance.
- Manage event and relationship types.
- Change calendar start and end times.
- Import/export data.

## Specific settings info

**Day fill Window**: This setting affects what time-frame the month overview counts as the day. For example, you may not want to worry about what you fill your time with before 4 AM, or after 11 PM because it's almost always sleep. Or maybe most of your life is already planned for and all you want to worry about is how you've used your time in the afternoon.

**Export events**: This exports the events in a machine-readable format (an ics file). It will also export all contacts associated with any of the events by default.

**Export journal**: This exports the events in a human-readable format meant to imitate a journal. Only events with a description/report are included. This is to encourage accurate and detailed record keeping.

**Appearance:&#32;**Select from a default theme --the Light and Dark themes are based on the default PMG themes. Make a custom theme by editing an existing theme and then**&#32;*pressing the save button*** which appears near the theme drop down selector. Whatever the theme colors are currently set to will become the new Custom theme after pressing the save button.  

**Importing Events/Contacts**: Be sure to import contacts before importing events. Events with contacts that aren't in your list will lose those links unless the auto-create toggle is on.

**Device Sharing**: share events and contacts with another Remembrance user either as a single transfer, or remember them as a sync partner — useful for spouses and companions alike.

## Privacy

Everything stays on your device. There is no account, no cloud, and no tracking. Network permissions only allow the app to send/receive data from other Book of Remembrance users, and only if you explicitly tell it to.

## Building from source

You need JDK 17. Then:

    ./gradlew assembleRelease

The APK lands in `app/build/outputs/apk/release/`. The release build is signed with the developer's key only when the keystore is present; without it the APK is unsigned, so for a quick build you can install, use `./gradlew assembleDebug` instead.

## Full documentation

The complete documentation for the app is in [docs/remembrance-documentation.html](https://github.com/GavOnyx/Book-of-Remembrance/blob/main/app/src/main/assets/remembrance-documentation.html) — open it in any browser. It is also bundled in the app itself: Settings → Download the full documentation.

## Disclaimer

This project is not affiliated with nor representative of the Church of Jesus Christ of Latter Day Saints. Any actions or statements or code is solely attributed to the individual who acted or produced such statements/code

## License

Copyright (c) 2026, GavOnyx
All rights reserved.

Redistribution and use in source and binary forms, with or without modification, are permitted provided that the following conditions are met:

1. Redistributions of source code must retain the above copyright notice, this list of conditions and the following disclaimer.

2. Redistributions in binary form must reproduce the above copyright notice, this list of conditions and the following disclaimer in the documentation and/or other materials provided with the distribution.

THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT HOLDER OR CONTRIBUTORS BE LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
