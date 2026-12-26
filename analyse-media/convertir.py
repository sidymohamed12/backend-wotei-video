"""Convertit au format ONNX le fichier publié par Marqo. Ne sert qu'à la construction de l'image Docker."""

import sys

import timm
import torch
from safetensors.torch import load_file

source, destination = sys.argv[1:]
modele = timm.create_model("vit_tiny_patch16_384", num_classes=2)
modele.load_state_dict(load_file(source))
torch.onnx.export(
    modele.eval(),
    (torch.zeros(1, 3, 384, 384),),
    destination,
    input_names=["pixel_values"],
    output_names=["logits"],
    opset_version=17,
    dynamo=False,
)
