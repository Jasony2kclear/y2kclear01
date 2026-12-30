#!/bin/sh
set -eu
cd "$(dirname "$0")/.."
TEAM_HOME=$(mktemp -d)
export TEAM_HOME
trap 'rm -rf "$TEAM_HOME"' EXIT
export PATH="$TEAM_HOME:$PATH"
cat > "$TEAM_HOME/codex" <<'MOCK'
#!/bin/sh
cat >/dev/null
while [ "$1" != "-o" ]; do shift; done
echo "${ANSWER:-invalid}" > "$2"
MOCK
chmod +x "$TEAM_HOME/codex"
bin/team new '测试工单' | grep 需求
export ANSWER='{"passed":true,"evidence":"模拟通过"}'
bin/team run 1 --until-review | grep 待发布
if bin/team run 1; then exit 1; fi
bin/team back 1 验证 '增加边界测试'
ANSWER='{"passed":false,"evidence":"边界失败"}' bin/team run 1 && exit 1
bin/team list | grep '验证.*阻塞'
bin/team back 1 实现 修复
ANSWER=bad bin/team run 1 && exit 1
bin/team show 1 | grep 调用失败
bin/team run 1 --until-review | grep 待发布
bin/team pass 1 '模拟批准与交付'
bin/team run 1
bin/team run 1 | grep 完成
bin/team show 1 | grep 边界失败
