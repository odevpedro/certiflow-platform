#!/usr/bin/env python3
"""CertiFlow seed script - populates LocalStack with demo data."""

import json
import subprocess
import uuid
from datetime import datetime, timezone, timedelta

AWS_BASE = ["aws", "--endpoint-url=http://localhost:4566", "--region=us-east-1"]

def aws(*args, **kwargs):
    cmd = AWS_BASE + list(args)
    input_data = kwargs.get("input")
    result = subprocess.run(cmd, capture_output=True, text=True, input=input_data)
    if result.returncode != 0:
        print(f"WARN: Command failed: {' '.join(cmd)}")
        print(f"  stderr: {result.stderr.strip()}")
    return result.stdout.strip()

def put_dynamo(item):
    aws("dynamodb", "put-item",
        "--table-name", "certiflow-main",
        "--item", json.dumps(item))

def now_iso():
    return datetime.now(timezone.utc).isoformat()

def future_iso(days=365):
    return (datetime.now(timezone.utc) + timedelta(days=days)).isoformat()

def main():
    print("=== CertiFlow Seed Data ===")

    # ------------------------------------------------------------------ #
    # 1. Starter Tenant
    # ------------------------------------------------------------------ #
    tenant_id = str(uuid.uuid4())
    put_dynamo({
        "PK": {"S": f"TENANT#{tenant_id}"},
        "SK": {"S": "METADATA"},
        "GSI4PK": {"S": "TENANT"},
        "GSI4SK": {"S": f"CREATED#{now_iso()}"},
        "id": {"S": tenant_id},
        "name": {"S": "Construtora Horizonte"},
        "plan": {"S": "Professional"},
        "document_types": {"L": [
            {"S": "Contrato Social"},
            {"S": "Certidão Negativa"},
            {"S": "Seguro de Responsabilidade Civil"},
            {"S": "Certificado Técnico NR-10"},
            {"S": "Documento de Identificação"},
        ]},
        "status": {"S": "ACTIVE"},
        "created_at": {"S": now_iso()},
        "updated_at": {"S": now_iso()},
    })
    print(f"  Tenant: Construtora Horizonte (ID: {tenant_id})")

    # ------------------------------------------------------------------ #
    # 2. Users
    # ------------------------------------------------------------------ #
    users = [
        ("admin@certiflow.local", "ADMIN", "Admin", "CertiFlow"),
        ("analista@certiflow.local", "ANALYST", "Maria", "Santos"),
        ("auditor@certiflow.local", "AUDITOR", "Carlos", "Lima"),
    ]

    user_ids = {}
    for email, role, first, last in users:
        uid = str(uuid.uuid4())
        user_ids[role] = uid
        put_dynamo({
            "PK": {"S": f"TENANT#{tenant_id}"},
            "SK": {"S": f"USER#{uid}"},
            "GSI2PK": {"S": "EMAIL"},
            "GSI2SK": {"S": email},
            "id": {"S": uid},
            "tenant_id": {"S": tenant_id},
            "email": {"S": email},
            "password_hash": {"S": "$2b$12$placeholder"},
            "first_name": {"S": first},
            "last_name": {"S": last},
            "role": {"S": role},
            "status": {"S": "ACTIVE"},
            "created_at": {"S": now_iso()},
            "updated_at": {"S": now_iso()},
        })
        print(f"  User: {email} ({role})")

    # ------------------------------------------------------------------ #
    # 3. Supplier
    # ------------------------------------------------------------------ #
    supplier_id = str(uuid.uuid4())
    put_dynamo({
        "PK": {"S": f"TENANT#{tenant_id}"},
        "SK": {"S": f"SUPPLIER#{supplier_id}"},
        "GSI1PK": {"S": f"SUPPLIER#ACTIVE"},
        "GSI1SK": {"S": f"{supplier_id}"},
        "id": {"S": supplier_id},
        "tenant_id": {"S": tenant_id},
        "company_name": {"S": "EletroSafe Manutenção Ltda."},
        "cnpj": {"S": "12.345.678/0001-90"},
        "category": {"S": "Manutenção Elétrica"},
        "email": {"S": "fornecedor@certiflow.local"},
        "phone": {"S": "+55 11 99999-8888"},
        "status": {"S": "ACTIVE"},
        "created_at": {"S": now_iso()},
        "updated_at": {"S": now_iso()},
    })
    print(f"  Supplier: EletroSafe Manutenção Ltda. (ID: {supplier_id})")

    # ------------------------------------------------------------------ #
    # 4. Document Requirements
    # ------------------------------------------------------------------ #
    requirements = [
        ("Contrato Social", "Documento de constituição da empresa registrado em junta comercial", True, 365),
        ("Certidão Negativa", "Certidão negativa de débitos federais, estaduais e municipais", True, 180),
        ("Seguro de Responsabilidade Civil", "Apólice de seguro de responsabilidade civil profissional", True, 365),
        ("Certificado Técnico NR-10", "Certificado de capacitação técnica em instalações elétricas NR-10", True, 365),
        ("Documento de Identificação", "Cópia do RG e CPF dos responsáveis técnicos", True, 730),
    ]

    req_ids = {}
    for name, desc, mandatory, validity in requirements:
        req_id = str(uuid.uuid4())
        req_ids[name] = req_id
        put_dynamo({
            "PK": {"S": f"TENANT#{tenant_id}"},
            "SK": {"S": f"REQUIREMENT#{req_id}"},
            "id": {"S": req_id},
            "tenant_id": {"S": tenant_id},
            "name": {"S": name},
            "description": {"S": desc},
            "mandatory": {"BOOL": mandatory},
            "validity_days": {"N": str(validity)},
            "created_at": {"S": now_iso()},
            "updated_at": {"S": now_iso()},
        })
        print(f"  Requirement: {name}")

    # ------------------------------------------------------------------ #
    # 5. Supplier User
    # ------------------------------------------------------------------ #
    supplier_uid = str(uuid.uuid4())
    put_dynamo({
        "PK": {"S": f"TENANT#{tenant_id}"},
        "SK": {"S": f"USER#{supplier_uid}"},
        "GSI2PK": {"S": "EMAIL"},
        "GSI2SK": {"S": "fornecedor@certiflow.local"},
        "id": {"S": supplier_uid},
        "tenant_id": {"S": tenant_id},
        "supplier_id": {"S": supplier_id},
        "email": {"S": "fornecedor@certiflow.local"},
        "password_hash": {"S": "$2b$12$placeholder"},
        "first_name": {"S": "João"},
        "last_name": {"S": "Silva"},
        "role": {"S": "SUPPLIER"},
        "status": {"S": "ACTIVE"},
        "created_at": {"S": now_iso()},
        "updated_at": {"S": now_iso()},
    })
    print(f"  Supplier User: fornecedor@certiflow.local")

    # ------------------------------------------------------------------ #
    # 6. Sample documents (one submitted per requirement for this supplier)
    # ------------------------------------------------------------------ #
    for req_name, req_id in req_ids.items():
        doc_id = str(uuid.uuid4())
        put_dynamo({
            "PK": {"S": f"TENANT#{tenant_id}"},
            "SK": {"S": f"DOCUMENT#{doc_id}"},
            "GSI1PK": {"S": f"DOCUMENT#PENDING"},
            "GSI1SK": {"S": f"SUPPLIER#{supplier_id}#{now_iso()}"},
            "GSI3PK": {"S": "EXPIRATION"},
            "GSI3SK": {"S": future_iso(365)},
            "GSI4PK": {"S": f"TENANT#{tenant_id}"},
            "GSI4SK": {"S": f"DOCUMENT#{now_iso()}"},
            "id": {"S": doc_id},
            "tenant_id": {"S": tenant_id},
            "supplier_id": {"S": supplier_id},
            "requirement_id": {"S": req_id},
            "requirement_name": {"S": req_name},
            "file_name": {"S": f"{req_name.lower().replace(' ', '_')}.pdf"},
            "file_type": {"S": "application/pdf"},
            "file_size": {"N": "102400"},
            "s3_key": {"S": f"documents/{tenant_id}/{supplier_id}/{doc_id}.pdf"},
            "status": {"S": "PENDING"},
            "submitted_by": {"S": supplier_uid},
            "submitted_at": {"S": now_iso()},
            "expires_at": {"S": future_iso(365)},
            "created_at": {"S": now_iso()},
            "updated_at": {"S": now_iso()},
        })
        print(f"  Document: {req_name} (PENDING)")

    # ------------------------------------------------------------------ #
    # Summary
    # ------------------------------------------------------------------ #
    print()
    print("=" * 60)
    print("  CertiFlow Seed Data Summary")
    print("=" * 60)
    print(f"  Tenant:        Construtora Horizonte")
    print(f"  Tenant ID:     {tenant_id}")
    print(f"  Plan:          Professional")
    print(f"  Users created: {len(users) + 1}")
    print(f"  Supplier:      EletroSafe Manutenção Ltda.")
    print(f"  Requirements:  {len(requirements)}")
    print(f"  Documents:     {len(requirements)} (PENDING)")
    print()
    print("  Credentials:")
    print(f"    Admin:     admin@certiflow.local / certiflow123")
    print(f"    Analyst:   analista@certiflow.local / certiflow123")
    print(f"    Auditor:   auditor@certiflow.local / certiflow123")
    print(f"    Supplier:  fornecedor@certiflow.local / certiflow123")
    print()

if __name__ == "__main__":
    main()
