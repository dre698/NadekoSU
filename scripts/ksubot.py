import asyncio
import os
import random
import re
import sys, json
from pathlib import Path
from telebot import asyncio_helper
from telebot.asyncio_helper import ApiTelegramException
from telebot.async_telebot import AsyncTeleBot
from telebot.types import (InputMediaDocument, InputRichBlockDocument, InputRichBlockParagraph,
                           InputRichBlockPreformatted, InputRichBlockSectionHeading, InputRichMessage,
                           RichBlockCaption, RichTextBold)

BOT_TOKEN = os.environ.get("BOT_TOKEN")
CHAT_ID = os.environ.get("CHAT_ID")
MESSAGE_THREAD_ID = os.environ.get("MESSAGE_THREAD_ID")
DEVELOPING_THREAD_ID = os.environ.get("DEVELOPING_THREAD_ID")
TITLE = os.environ.get("TITLE")
VERSION = os.environ.get("VERSION")
BRANCH = os.environ.get("BRANCH")

# Credentials for the local Telegram Bot API server
# (repo secrets TELEGRAM_API_ID / TELEGRAM_API_HASH, create them at https://my.telegram.org).
API_ID = os.environ.get("API_ID")
API_HASH = os.environ.get("API_HASH")

BOT_API_BASE_URL = "http://127.0.0.1:8081"

asyncio_helper.API_URL = f"{BOT_API_BASE_URL}/bot{{0}}/{{1}}"
asyncio_helper.FILE_URL = f"{BOT_API_BASE_URL}/file/bot{{0}}/{{1}}"
asyncio_helper.REQUEST_TIMEOUT = 350

GITHUB_EVENT = json.loads(open(os.environ.get("GITHUB_EVENT_PATH"), "r").read())
GITHUB_REF_TYPE = os.environ.get("GITHUB_REF_TYPE")

COMMIT_MAX_LENGTH = 1000

# App icon used as the thumbnail of the APK card (JPEG, <=320px, <200kB)
THUMB_PATH = Path(__file__).resolve().parent / "ksubot_thumb.jpg"

commit_message = ''

def _head_commit_message() -> str:
    msg = GITHUB_EVENT["head_commit"]["message"]
    if len(msg) > COMMIT_MAX_LENGTH:
        msg = msg[:COMMIT_MAX_LENGTH - 3] + '...'
    return msg.strip()

try:
    # Prefer head_commit: it's always present for a normal push and reliably
    # points at the latest commit, so try it first instead of only as a fallback.
    if 'head_commit' in GITHUB_EVENT and GITHUB_EVENT.get('head_commit'):
        commit_message = _head_commit_message()
    elif 'commits' in GITHUB_EVENT and GITHUB_EVENT['commits']:
        commits = GITHUB_EVENT['commits']
        built = ''
        i = len(commits)
        for commit in commits[::-1]:
            msg = commit.get('message', '').strip()
            author = commit.get('author', {}).get('username') or commit.get('author', {}).get('name') or 'unknown'
            msg += ' by ' + author
            if len(msg) + 1 + len(built) > COMMIT_MAX_LENGTH:
                built = f'(other {i} commits)\n{built}'
                break
            else:
                built = f'{msg}\n{built}\n'
            i -= 1
        commit_message = built.strip()
    else:
        commit_message = ''

    if not commit_message:
        commit_message = '(no commit message)'
except:
    from traceback import print_exc
    print_exc()
    commit_message = '(Unexpected Error! So no commit message)'

async def start_bot_api():
    print("[+] Starting Telegram Bot API")
    import subprocess
    global process
    process = subprocess.Popen(["./telegram-bot-api-binary", f"--api-id={API_ID}", f"--api-hash={API_HASH}", "--local"])

async def wait_for_bot_api():
    import aiohttp
    await start_bot_api()
    print("[+] Waiting for Telegram Bot API to start...")
    async with aiohttp.ClientSession() as session:
        for count in range(30):
            try:
                async with session.get(f"{BOT_API_BASE_URL}/bot{BOT_TOKEN}/getMe") as response:
                    if response.status < 500:
                        print("[+] Telegram Bot API started")
                        break
            except:
                print("Still wait..." + str(count))
                await asyncio.sleep(1)
        else:
            process.kill()
            print("[-] Failed to start Telegram Bot API")
            exit(1)
        return

def get_rich_message():
    blocks = [
        InputRichBlockSectionHeading(text=RichTextBold(TITLE), size=1),
        InputRichBlockParagraph(text=f"Branch: {BRANCH} · #ci_{VERSION}"),
        InputRichBlockPreformatted(text=commit_message),
    ]
    return InputRichMessage(blocks=blocks, skip_entity_detection=True)

ARCH_PATTERNS = {
    r'arm64|aarch64': 'arm64-v8a',
    r'armv7|armeabi': 'armeabi-v7a',
    r'x86_64|amd64': 'x86_64',
    r'x86|i686': 'x86',
    r'riscv64': 'riscv64',
}

def detect_arch_from_filename(apk_path):
    """Detect architecture from APK filename"""
    name = os.path.splitext(os.path.basename(apk_path))[0].lower()

    for pattern, arch in ARCH_PATTERNS.items():
        if re.search(pattern, name):
            return arch
    return None

def get_document_caption(apk_path):
    arch = detect_arch_from_filename(apk_path)
    if arch is None:
        # Universal APK: no caption
        return None
    if arch == 'arm64-v8a':
        return RichBlockCaption(text=[RichTextBold(arch), " (Recommended for most devices)"])
    return RichBlockCaption(text=RichTextBold(arch))

def check_environ():
    global CHAT_ID, MESSAGE_THREAD_ID, DEVELOPING_THREAD_ID
    if BOT_TOKEN is None:
        print("[-] Invalid BOT_TOKEN")
        exit(1)
    if CHAT_ID is None:
        print("[-] Invalid CHAT_ID")
        exit(1)
    else:
        try:
            CHAT_ID = int(CHAT_ID)
        except:
            pass
    if not API_ID or not API_HASH:
        print("[-] Invalid API_ID / API_HASH, set the TELEGRAM_API_ID and TELEGRAM_API_HASH secrets")
        exit(1)
    if TITLE is None:
        print("[-] Invalid TITLE")
        exit(1)
    if VERSION is None:
        print("[-] Invalid VERSION")
        exit(1)
    if BRANCH is None:
        print("[-] Invalid BRANCH")
        exit(1)
    if MESSAGE_THREAD_ID and MESSAGE_THREAD_ID != "":
        try:
            MESSAGE_THREAD_ID = int(MESSAGE_THREAD_ID)
        except:
            print("[-] Invalid MESSAGE_THREAD_ID")
            exit(1)
    else:
        MESSAGE_THREAD_ID = None
    if DEVELOPING_THREAD_ID and DEVELOPING_THREAD_ID != "":
        try:
            DEVELOPING_THREAD_ID = int(DEVELOPING_THREAD_ID)
        except:
            print("[-] Invalid DEVELOPING_THREAD_ID")
            exit(1)
    else:
        DEVELOPING_THREAD_ID = None

async def send_rich_message(bot: AsyncTeleBot, chat_id: int, rich_message: InputRichMessage, message_thread_id=None):
    try:
        await asyncio.sleep(random.uniform(0.2, 0.8))
        return await bot.send_rich_message(chat_id=chat_id, rich_message=rich_message, message_thread_id=message_thread_id)
    except ApiTelegramException as e:
        if e.error_code != 429:
            raise
        retry_after = e.result_json['parameters']['retry_after']
        print(f"[-] Hit Telegram flood limit, retrying after {retry_after} seconds...")
        await asyncio.sleep(retry_after)
        return await send_rich_message(bot, chat_id, rich_message, message_thread_id)

async def main():
    print("[+] Uploading to telegram")
    check_environ()
    files = sys.argv[1:]
    print("[+] Files:", files)
    if len(files) <= 0:
        print("[-] No files to upload")
        exit(1)
    if TITLE.lower() == "spoofed-manager" and (BRANCH != "main" and GITHUB_REF_TYPE != "tag"):
        print("[!] Spoofed Manager is not allowed to be uploaded for non-main branch")
        return
    await wait_for_bot_api()
    print("[+] Logging in Telegram with bot")
    bot = AsyncTeleBot(BOT_TOKEN)

    def build_message(with_thumb: bool):
        rich_message = get_rich_message()
        docs = []
        for file in files:
            if os.path.basename(file).find("debug") != -1:
                # If the filename contains "debug", skip it.
                continue
            media = InputMediaDocument(
                media=Path(file).resolve().as_uri(),
                thumbnail=THUMB_PATH.as_uri() if with_thumb else None)
            docs.append(InputRichBlockDocument(document=media, caption=get_document_caption(file)))
        rich_message.blocks = docs + rich_message.blocks
        return rich_message

    use_thumb = THUMB_PATH.is_file()
    rich_message = build_message(use_thumb)
    print("[+] Rich message: ")
    print("---")
    print(rich_message.to_json())
    print("---")
    print("[+] Sending")
    try:
        await send_rich_message(bot=bot, chat_id=CHAT_ID, rich_message=rich_message, message_thread_id=MESSAGE_THREAD_ID)
    except ApiTelegramException as e:
        if not use_thumb:
            raise
        print(f"[!] Sending with thumbnail failed ({e}), retrying without thumbnail")
        await send_rich_message(bot=bot, chat_id=CHAT_ID, rich_message=build_message(False), message_thread_id=MESSAGE_THREAD_ID)
    print("[+] Done!")

if __name__ == "__main__":
    try:
        asyncio.run(main())
    except Exception as e:
        print(f"[-] An error occurred: {e}")
    finally:
        try:
            process.kill()
        except:
            pass
