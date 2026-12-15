import json
import pathlib
import unittest

class CatalogTest(unittest.TestCase):
    def test_catalog(self):
        path = pathlib.Path(__file__).resolve().parents[1] / "app/src/main/assets/catalog.json"
        data = json.loads(path.read_text(encoding="utf-8"))
        self.assertGreaterEqual(len(data), 1000)
        self.assertEqual(len(data),len({e["emoji"].replace("\ufe0f","") for e in data}))
        for e in data:
            for k in ("emoji","name","englishName","meaning","meaningEn","example","exampleEn","category"):
                self.assertTrue(e[k].strip(), (e["emoji"],k))
            self.assertIsInstance(e["generated"],bool)

if __name__ == "__main__":
    unittest.main()
