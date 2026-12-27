def test_summarize_text(client, fake_provider):
    response = client.post(
        "/api/v1/documents/summarize",
        json={"filename": "notes.txt", "text": "Pegasus is a winged horse. " * 50},
    )
    assert response.status_code == 200
    assert response.json()["summary"] == "Fake Pegasus reply"
    prompt = fake_provider.last_messages[-1]["content"]
    assert "notes.txt" in prompt


def test_summarize_rejects_empty_document(client):
    response = client.post(
        "/api/v1/documents/summarize", json={"filename": "empty.txt", "text": "   "}
    )
    assert response.status_code == 400


def test_summarize_plain_text_file_upload(client):
    response = client.post(
        "/api/v1/documents/summarize-file",
        files={"file": ("notes.txt", b"Pegasus flies at dawn.", "text/plain")},
    )
    assert response.status_code == 200
    assert response.json()["summary"] == "Fake Pegasus reply"
