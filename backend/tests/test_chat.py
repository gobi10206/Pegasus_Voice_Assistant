def test_chat_returns_reply(client, fake_provider):
    response = client.post("/api/v1/chat", json={"message": "Hello Pegasus"})
    assert response.status_code == 200
    body = response.json()
    assert body["reply"] == "Fake Pegasus reply"
    assert body["provider"] == "fake"


def test_memory_and_language_are_injected(client, fake_provider):
    response = client.post(
        "/api/v1/chat",
        json={
            "message": "מה שלומי",
            "language": "ta",
            "memory": [{"key": "name", "value": "Gobi"}],
            "history": [{"role": "user", "content": "hi"}, {"role": "assistant", "content": "hello"}],
        },
    )
    assert response.status_code == 200
    system = fake_provider.last_messages[0]["content"]
    assert "Tamil" in system
    assert "name: Gobi" in system
    roles = [message["role"] for message in fake_provider.last_messages]
    assert roles == ["system", "user", "assistant", "user"]


def test_health_lists_no_providers_without_config(client):
    response = client.get("/api/v1/health")
    assert response.status_code == 200
    assert response.json()["status"] == "ok"
