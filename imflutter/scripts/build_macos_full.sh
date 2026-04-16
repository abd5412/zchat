#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_DIR="$(cd "${SCRIPT_DIR}/.." && pwd)"

RESET_APP_DATA="${RESET_APP_DATA:-0}"
APP_PREFS_PLIST="${HOME}/Library/Containers/com.example.zchat/Data/Library/Preferences/com.example.zchat.plist"

prompt_or_env() {
  local var_name="$1"
  local prompt_text="$2"
  local example_text="$3"
  local default_value="${4:-}"
  local current_value="${!var_name:-}"

  if [[ -n "${current_value}" ]]; then
    printf 'Using %s from environment: %s\n' "${var_name}" "${current_value}"
    return
  fi

  local input=""
  if [[ -n "${default_value}" ]]; then
    read -r -p "${prompt_text} (示例: ${example_text}, 默认: ${default_value}): " input
    input="${input:-${default_value}}"
  else
    while [[ -z "${input}" ]]; do
      read -r -p "${prompt_text} (示例: ${example_text}): " input
      if [[ -z "${input}" ]]; then
        echo "${var_name} 不能为空，请重新输入。"
      fi
    done
  fi

  printf -v "${var_name}" '%s' "${input}"
}

echo "请填写构建参数："
prompt_or_env "API_BASE_URL" "请输入 API_BASE_URL" "https://example.com 或 http://192.168.1.100:8188"
prompt_or_env "API_PREFIX" "请输入 API_PREFIX" "/api" "/api"
prompt_or_env "WS_URL" "请输入 WS_URL" "wss://example.com/api/ws 或 ws://192.168.1.100:8089/ws"

cd "${PROJECT_DIR}"
if [[ "${RESET_APP_DATA}" == "1" ]]; then
  echo "[0/3] reset local app cache"
  rm -f "${APP_PREFS_PLIST}"
fi

echo "[1/3] flutter clean"
flutter clean

echo "[2/3] flutter pub get"
flutter pub get

echo "[3/3] flutter build macos --release"
flutter build macos --release \
  --dart-define=API_BASE_URL="${API_BASE_URL}" \
  --dart-define=API_PREFIX="${API_PREFIX}" \
  --dart-define=WS_URL="${WS_URL}"

echo "Build finished:"
echo "${PROJECT_DIR}/build/macos/Build/Products/Release/zchat.app"
