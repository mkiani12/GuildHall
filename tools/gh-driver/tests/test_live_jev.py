import io
import os
import unittest

from PIL import Image, ImageDraw

from gh_driver.cli import _parse_box_answer
from gh_driver.jev import DEFAULT_MODEL, JevClient, JevError, load_api_key


def _red_square_png(size=512):
    image = Image.new("RGB", (size, size), "white")
    draw = ImageDraw.Draw(image)
    margin = size // 8
    draw.rectangle([margin, margin, size - margin, size - margin], fill=(220, 0, 0))
    buf = io.BytesIO()
    image.save(buf, format="PNG")
    return buf.getvalue()


@unittest.skipUnless(os.environ.get("GH_DRIVER_JEV_LIVE") == "1", "live Jev test")
class LiveJevTest(unittest.TestCase):
    def setUp(self):
        self.client = JevClient(api_key=load_api_key())

    def test_live_text_choice(self):
        response = self.client.decide(
            "Screen has buttons Pass and Play, Nearby, Online",
            {
                "choice": {
                    "type": "choice",
                    "question": "Which button starts a local hotseat game?",
                    "criteria": {
                        "pass_play": "Pass and Play button",
                        "nearby": "Nearby button",
                        "online": "Online button",
                    },
                }
            },
        )
        self.assertEqual(response["answers"]["choice"]["choice"], "pass_play")
        if "model" in response:
            self.assertEqual(response["model"], DEFAULT_MODEL)
        billing = response.get("usage", {}).get("opencode", {}).get("billing_source")
        if billing is not None:
            self.assertEqual(billing, "free")

    def test_live_image_noul(self):
        response = self.client.decide(
            ["An image containing a shape", "<image-1>"],
            {
                "is_red": {
                    "type": "noul",
                    "question": "Is the rectangle red?",
                    "instructions": "Answer whether the main shape in the image is red.",
                }
            },
            images=[_red_square_png()],
        )
        self.assertGreater(response["answers"]["is_red"]["noul"], 0.5)
        billing = response.get("usage", {}).get("opencode", {}).get("billing_source")
        if billing is not None:
            self.assertEqual(billing, "free")

    def test_live_dict_state_choice(self):
        response = self.client.decide(
            {
                "instruction": "get me into a risk game",
                "goals": {
                    "play_risk": "play risk, start default pass-and-play risk_world",
                    "play_chinatown": "play chinatown_1965",
                },
            },
            {
                "goal": {
                    "type": "choice",
                    "question": "Choose the goal that best matches the user's instruction.",
                    "criteria": {
                        "play_risk": "play risk, start default pass-and-play risk_world",
                        "play_chinatown": "play chinatown_1965",
                    },
                }
            },
        )
        answer = response["answers"]["goal"]
        self.assertEqual(answer["type"], "choice")
        self.assertEqual(answer["choice"], "play_risk")
        self.assertIsInstance(answer["confidence"], (int, float))
        self.assertGreaterEqual(answer["confidence"], 0.7)
        self.assertIn("probabilities", answer)

        screen_response = self.client.decide(
            {
                "screen_id": "home",
                "types": ["android.widget.Button"],
                "visible_text": ["Pass and Play", "Online"],
                "nodes": [{"testTag": "guildhall_home_screen"}],
            },
            {
                "screen": {
                    "type": "choice",
                    "question": "Identify which GuildHall screen is currently displayed.",
                    "criteria": {
                        "home": "GuildHall Home Hub",
                        "lobby": "Risk Lobby",
                        "unknown": "none of the known screens",
                    },
                }
            },
        )
        screen_answer = screen_response["answers"]["screen"]
        self.assertEqual(screen_answer["type"], "choice")
        self.assertEqual(screen_answer["choice"], "home")
        self.assertIn("probabilities", screen_answer)
        billing = screen_response.get("usage", {}).get("opencode", {}).get("billing_source")
        if billing is not None:
            self.assertEqual(billing, "free")

    def test_live_list_state_choice(self):
        response = self.client.decide(
            [
                "Instruction: start a local pass-and-play game",
                "Criteria: local=Pass and Play; online=Play online",
            ],
            {
                "goal": {
                    "type": "choice",
                    "question": "Choose the option that best matches the instruction.",
                    "criteria": {
                        "local": "Pass and Play",
                        "online": "Play online",
                    },
                }
            },
        )
        answer = response["answers"]["goal"]
        self.assertEqual(answer["type"], "choice")
        self.assertEqual(answer["choice"], "local")
        self.assertIn("probabilities", answer)

    def test_live_box_question_with_image(self):
        questions = {
            "target": {
                "type": "box",
                "question": "Where is the red square in this screenshot?",
                "instructions": (
                    "Return a normalized bounding box [x1, y1, x2, y2] with "
                    "coordinates in 0..1, where (0, 0) is the top-left of the "
                    "screenshot and (1, 1) is the bottom-right."
                ),
            }
        }
        state = {"task": "locate", "target": "red square"}
        try:
            response = self.client.decide(
                state, questions, images=[_red_square_png()]
            )
        except JevError as exc:
            # The current gateway/model rejects box questions with
            # HTTP 400 api_usage_error ("Invalid request.").
            self.assertEqual(exc.code, "http_400", str(exc))
            self.assertIn("api_usage_error", str(exc))
            self.assertIn("Invalid request", str(exc))
            print(f"[live-jev] box question rejected by gateway: {exc}", flush=True)
            return
        print(f"[live-jev] box response: {response}", flush=True)
        parsed = _parse_box_answer(response)
        self.assertIsNotNone(parsed, f"unparsed box response: {response}")
        box, confidence = parsed
        self.assertEqual(len(box), 4)
        self.assertTrue(all(0.0 <= value <= 1.0 for value in box))
        self.assertLess(box[0], box[2])
        self.assertLess(box[1], box[3])


if __name__ == "__main__":
    unittest.main()
