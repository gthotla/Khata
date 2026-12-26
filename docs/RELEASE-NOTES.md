# Release notes rules

Follow these for the notes of every tag and GitHub release.

Save the notes as `docs/releases/vX.Y.Z.md` and merge them **before** the tag is pushed. The release workflow publishes that file exactly as written, and stops if it is missing.

## Audience and voice

- Write for an ordinary person who uses Khata, not a developer.
- Plain words, short sentences.
- Say what the person can now do or see, not how it was built.

## Format

- Release title: `Khata X.Y.Z`. The workflow adds it, so do not repeat it in the file.
- Sections, in this order, leaving out any that would be empty:
  - **Before you update**: only when people must do something (for example, uninstall first). Say what happens to their data.
  - **New**: things they could not do before.
  - **Improved**: things that work or look better.
  - **Fixed**: problems that are gone.
- One sentence per item, one change per item.
- End with a **How to install** line.

## Never include

- File, class, library or database names.
- Branch, commit or pull request names or numbers.
- The automatic "Full Changelog" text or link. Do not use GitHub's "Generate release notes".
- Internal work such as refactoring, build setup, tests or documentation.
- Any mention of AI tools, assistants or co-authors.

## How to gather the changes

1. Find the previous released tag: `gh release list`.
2. Read what changed since it: `git log PREVIOUS_TAG..NEW_REF` and the diff.
3. Keep only what a user would notice.
4. Check every item against the code or the running app of the build being released. Commit messages alone are not proof.
5. Never invent or guess a change. If unsure, leave it out or ask.

## Template

```markdown
## Before you update
<What the person must do, and what happens if they do not.>

## New
- You can now <do something>.

## Improved
- <Something> is now <easier, clearer or faster>.

## Fixed
- <The problem the person saw> no longer happens.

**How to install:** Download the Khata app file below, open it on your Android phone, and allow the install if your phone asks.
```

## Examples

The features below only illustrate the style. Do not copy them into real notes.

Good:

```markdown
## New
- You can now save a month's summary as a PDF or a photo and share it.

## Improved
- Your accounts now show bank logos, so they are easier to tell apart.

## Fixed
- The payment screen now finds the UPI apps installed on your phone.

**How to install:** Download the Khata app file below, open it on your Android phone, and allow the install if your phone asks.
```

Bad (technical, names code, lists internal work, nothing a user can act on):

```markdown
## Changes
- Refactored ReportsViewModel and added PdfExporter.kt (PR #3)
- Bumped KhataDb to v5 with MIGRATION_4_5
- Fix queryIntentActivities flags in UpiPay
**Full Changelog**: https://github.com/OWNER/REPO/compare/v1.0.1...v1.0.2
```

## Final check

- [ ] The file is `docs/releases/vX.Y.Z.md` and matches the version being released.
- [ ] Someone who has never seen the code understands every line.
- [ ] Every item is really in this build.
- [ ] No technical names, numbers, links to changes, or AI or co-author mentions.
- [ ] Empty sections are removed.
- [ ] "Before you update" is there if people must do something.
- [ ] "How to install" is the last line.
