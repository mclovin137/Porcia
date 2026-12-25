#!/usr/bin/env python3
"""Cria os recursos da AWS que a Pórcia usa e uma identidade por serviço, cada uma com a própria política.

Roda dentro do emulador (imagem -compat, que traz boto3) e pode ser repetido. Imprime em JSON a chave de cada serviço:
{"catalogo": {"id": "...", "segredo": "..."}, "pedidos": {...}}. As chaves antigas do serviço são apagadas.
"""
import json
import pathlib
import sys

import boto3

PASTA = pathlib.Path(__file__).resolve().parent
RECEBIMENTOS_ATE_DESCARTAR = "5"


def fila(sqs, nome):
    descarte = sqs.create_queue(QueueName=f"{nome}-descarte", Attributes={"MessageRetentionPeriod": "1209600"})["QueueUrl"]
    arn = sqs.get_queue_attributes(QueueUrl=descarte, AttributeNames=["QueueArn"])["Attributes"]["QueueArn"]
    sqs.create_queue(QueueName=nome)
    sqs.set_queue_attributes(QueueUrl=sqs.get_queue_url(QueueName=nome)["QueueUrl"], Attributes={
        "VisibilityTimeout": "30", "ReceiveMessageWaitTimeSeconds": "10",
        "RedrivePolicy": json.dumps({"deadLetterTargetArn": arn, "maxReceiveCount": RECEBIMENTOS_ATE_DESCARTAR})})


def tabela(dynamo, nome):
    if nome in dynamo.list_tables()["TableNames"]:
        return
    dynamo.create_table(
        TableName=nome, BillingMode="PAY_PER_REQUEST",
        KeySchema=[{"AttributeName": "sessao", "KeyType": "HASH"}, {"AttributeName": "produto", "KeyType": "RANGE"}],
        AttributeDefinitions=[{"AttributeName": "sessao", "AttributeType": "S"}, {"AttributeName": "produto", "AttributeType": "N"}])
    dynamo.get_waiter("table_exists").wait(TableName=nome)
    dynamo.update_time_to_live(TableName=nome, TimeToLiveSpecification={"Enabled": True, "AttributeName": "vence_em"})


def identidade(iam, servico):
    nome = f"porcia-{servico}"
    try:
        iam.create_user(UserName=nome)
    except iam.exceptions.EntityAlreadyExistsException:
        pass
    iam.put_user_policy(UserName=nome, PolicyName="acesso", PolicyDocument=(PASTA / "politicas" / f"{servico}.json").read_text())
    for antiga in iam.list_access_keys(UserName=nome)["AccessKeyMetadata"]:
        iam.delete_access_key(UserName=nome, AccessKeyId=antiga["AccessKeyId"])
    chave = iam.create_access_key(UserName=nome)["AccessKey"]
    return {"id": chave["AccessKeyId"], "segredo": chave["SecretAccessKey"]}


def main():
    s3 = boto3.client("s3")
    if "porcia-fotos" not in [b["Name"] for b in s3.list_buckets()["Buckets"]]:
        s3.create_bucket(Bucket="porcia-fotos")
    s3.put_public_access_block(Bucket="porcia-fotos", PublicAccessBlockConfiguration={
        "BlockPublicAcls": True, "IgnorePublicAcls": True, "BlockPublicPolicy": True, "RestrictPublicBuckets": True})
    tabela(boto3.client("dynamodb"), "porcia-carrinho")
    sqs = boto3.client("sqs")
    fila(sqs, "porcia-produtos")
    fila(sqs, "porcia-pedidos")
    iam = boto3.client("iam")
    json.dump({s: identidade(iam, s) for s in ("catalogo", "pedidos")}, sys.stdout)


if __name__ == "__main__":
    main()
