"""Environment for launching system programs from a frozen (PyInstaller) build."""

from __future__ import annotations

import os
import sys
from typing import Mapping

# Variables the PyInstaller bootloader points at its bundled libraries. For each
# one it saves the user's original value in "<NAME>_ORIG" when there was one.
_LIBRARY_PATH_VARS = ("LD_LIBRARY_PATH", "DYLD_LIBRARY_PATH", "DYLD_FRAMEWORK_PATH", "LIBPATH")


def system_env(
    environ: Mapping[str, str] | None = None,
    *,
    frozen: bool | None = None,
) -> dict[str, str]:
    """Return a copy of the environment that is safe for system programs.

    A one-file build exports LD_LIBRARY_PATH=<its temp dir> so that it finds its
    own bundled libraries. Child processes inherit it, and a system program then
    loads our copies of libtinfo, libssl, libz, ... instead of its own. On a
    distribution with an older glibc than the build machine this stops e.g. the
    browser wrapper script from starting at all ("GLIBC_2.42 not found"), so no
    app window ever opens.

    Restores the value the user started with, or removes the variable when it
    was not set. Outside a frozen build the environment is returned unchanged.
    """
    env = dict(os.environ if environ is None else environ)
    is_frozen = bool(getattr(sys, "frozen", False)) if frozen is None else frozen
    if not is_frozen:
        return env
    for name in _LIBRARY_PATH_VARS:
        original = env.pop(f"{name}_ORIG", None)
        if original is not None:
            env[name] = original
        else:
            env.pop(name, None)
    return env
