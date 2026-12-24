import unittest
from unittest import mock

from offlinetranslator import desktop_launcher, hotkey_watcher
from offlinetranslator.system_env import system_env


class TestSystemEnv(unittest.TestCase):
    def test_unfrozen_environment_is_left_alone(self):
        env = {"LD_LIBRARY_PATH": "/opt/cuda/lib", "PATH": "/usr/bin"}
        self.assertEqual(system_env(env, frozen=False), env)

    def test_frozen_drops_bundled_library_path(self):
        env = {"LD_LIBRARY_PATH": "/tmp/_MEIabc", "PATH": "/usr/bin"}
        self.assertEqual(system_env(env, frozen=True), {"PATH": "/usr/bin"})

    def test_frozen_restores_the_users_original_value(self):
        env = {
            "LD_LIBRARY_PATH": "/tmp/_MEIabc:/opt/cuda/lib",
            "LD_LIBRARY_PATH_ORIG": "/opt/cuda/lib",
            "PATH": "/usr/bin",
        }
        self.assertEqual(
            system_env(env, frozen=True),
            {"LD_LIBRARY_PATH": "/opt/cuda/lib", "PATH": "/usr/bin"},
        )

    def test_input_mapping_is_not_modified(self):
        env = {"LD_LIBRARY_PATH": "/tmp/_MEIabc"}
        system_env(env, frozen=True)
        self.assertEqual(env, {"LD_LIBRARY_PATH": "/tmp/_MEIabc"})


class TestBrowserLaunchEnvironment(unittest.TestCase):
    """The app window and the quick popup must not inherit the bundled library path."""

    def _launch_env(self, launch) -> dict:
        frozen_env = {"LD_LIBRARY_PATH": "/tmp/_MEIabc", "PATH": "/usr/bin"}
        with mock.patch.dict("os.environ", frozen_env, clear=True), \
                mock.patch("sys.frozen", True, create=True), \
                mock.patch("platform.system", return_value="Linux"), \
                mock.patch("shutil.which", side_effect=lambda n: "/usr/bin/brave-browser" if n == "brave-browser" else None), \
                mock.patch("subprocess.Popen") as popen:
            popen.return_value.poll.return_value = None
            launch()
        popen.assert_called_once()
        return popen.call_args.kwargs["env"]

    def test_app_window(self):
        env = self._launch_env(lambda: desktop_launcher._open_app_window("http://127.0.0.1:8765"))
        self.assertNotIn("LD_LIBRARY_PATH", env)
        self.assertEqual(env["PATH"], "/usr/bin")

    def test_quick_translate_popup(self):
        env = self._launch_env(lambda: hotkey_watcher.open_quick_popup("hello", "http://127.0.0.1:8765"))
        self.assertNotIn("LD_LIBRARY_PATH", env)


if __name__ == "__main__":
    unittest.main()
