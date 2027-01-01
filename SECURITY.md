# Security

Found a security problem? Please [report it privately](https://github.com/sudo-py-dev/CleanZip/security/advisories/new), not as a public issue.

Say which version you use, what can happen, and how to see it. An archive that shows it helps most. The newest version is the one that gets fixes.

## The safe folder

- A random key of 256 bits encrypts every file and its name with AES-GCM, in blocks that cannot be changed, moved or cut off without notice. Each file has its own key from it.
- The key is saved only closed: with the password and with the rescue code (PBKDF2-HMAC-SHA256, 600,000 rounds), and for the finger with a key in the chip of the phone that needs a strong finger or face.
- It is not made for a phone that somebody else controls while the folder is open.
