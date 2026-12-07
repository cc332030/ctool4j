#!/usr/bin/env python3
"""汇总本档位单测报告，输出用例数与失败数。

档位产物目录互不覆盖（jdk8 → target-8/build-8，其余 → target/build），
按档位只扫自己那棵目录即可覆盖当前档位已跑的全部模块——两档都扫会把上一次另一档位的
旧报告也算进来（同一 workspace 里先跑 25 档再跑 8 档时尤其明显）。
"""

import glob
import os
import re

total = failures = errors = 0

# 与根 build.gradle.kts 的 buildDirName 保持一致：档位目录在**每个模块**下（`<模块>/target-8/build-8`），
# 顶层 `target-8` 只是容器，报告不在那里
build_dir = 'build-8' if os.environ.get('JDK_VERSION', '8') == '8' else 'build'

for path in glob.glob('**/' + build_dir + '/test-results/test/TEST-*.xml', recursive=True):
    # testsuite 的属性在文件开头，读前 3000 字符足够，不必整份解析
    head = open(path, encoding='utf-8', errors='ignore').read(3000)

    def attr(name):
        found = re.search(name + r'="(\d+)"', head)
        return int(found.group(1)) if found else 0

    total += attr('tests')
    failures += attr('failures')
    errors += attr('errors')

print('JDK_VERSION={} tests={} failures={} errors={}'.format(
    os.environ.get('JDK_VERSION', ''), total, failures, errors))

if failures or errors:
    raise SystemExit(1)
