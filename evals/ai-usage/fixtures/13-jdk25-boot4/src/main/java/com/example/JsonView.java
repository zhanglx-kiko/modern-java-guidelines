package com.example;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonNode;

record JsonView(@JsonProperty("payload") JsonNode value) {}
